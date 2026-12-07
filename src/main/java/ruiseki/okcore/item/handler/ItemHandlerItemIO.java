
package ruiseki.okcore.item.handler;

import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.OptionalInt;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.item.ImmutableItemStack;
import com.gtnewhorizon.gtnhlib.item.InsertionItemStack;
import com.gtnewhorizon.gtnhlib.item.InventoryIterator;
import com.gtnewhorizon.gtnhlib.item.SimpleItemIO;

import ruiseki.okcore.helper.ItemHelpers;

public class ItemHandlerItemIO extends SimpleItemIO {

    private final IItemHandler handler;

    private int slotStackLimit = Integer.MAX_VALUE;

    public ItemHandlerItemIO(IItemHandler handler) {
        this.handler = Objects.requireNonNull(handler, "handler");
    }

    public IItemHandler getHandler() {
        return handler;
    }

    @Override
    protected @NotNull InventoryIterator iterator(int[] allowedSlots) {
        return new HandlerIterator(handler, allowedSlots, false, slotStackLimit);
    }

    @Override
    public @Nullable InventoryIterator simulatedSinkIterator() {
        return new HandlerIterator(handler, allowedSinkSlots, true, slotStackLimit);
    }

    @Override
    public void setSlotStackLimit(int limit) {
        slotStackLimit = Math.max(0, limit);
    }

    @Override
    public void resetSink() {
        super.resetSink();
        slotStackLimit = Integer.MAX_VALUE;
    }

    @Override
    public OptionalInt simulateStore(ImmutableItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return OptionalInt.of(0);
        }

        /*
         * IItemHandler does not expose a way to simulate shared inventory
         * constraints across multiple slots. Each insertItem(..., true)
         * observes the original inventory state.
         * Therefore this implementation only reports the simulation result
         * for handlers whose slot simulations are independent.
         */
        InventoryIterator iterator = simulatedSinkIterator();
        if (iterator == null) {
            return OptionalInt.empty();
        }

        InsertionItemStack insertion = new InsertionItemStack(stack);

        while (iterator.hasNext()) {
            iterator.next();

            insertion.set(iterator.insert(insertion, false));

            if (insertion.isEmpty()) {
                return OptionalInt.of(0);
            }
        }

        return OptionalInt.of(insertion.getStackSize());
    }

    private static final class HandlerIterator implements InventoryIterator {

        private final IItemHandler handler;
        private final int[] slots;
        private final boolean simulate;
        private final int slotStackLimit;

        private int cursor;
        private int currentSlot = -1;

        private HandlerIterator(IItemHandler handler, int[] allowedSlots, boolean simulate, int slotStackLimit) {
            this.handler = handler;
            this.simulate = simulate;
            this.slotStackLimit = slotStackLimit;
            this.slots = createSlots(handler, allowedSlots);
        }

        private static int[] createSlots(IItemHandler handler, int[] allowedSlots) {
            int slotCount = Math.max(0, handler.getSlots());

            if (allowedSlots == null) {
                int[] slots = new int[slotCount];

                for (int i = 0; i < slotCount; i++) {
                    slots[i] = i;
                }

                return slots;
            }

            boolean[] seen = new boolean[slotCount];
            int[] result = new int[Math.min(allowedSlots.length, slotCount)];
            int size = 0;

            for (int slot : allowedSlots) {
                if (slot < 0 || slot >= slotCount || seen[slot]) {
                    continue;
                }

                seen[slot] = true;
                result[size++] = slot;
            }

            return Arrays.copyOf(result, size);
        }

        @Override
        public boolean hasNext() {
            return cursor < slots.length;
        }

        @Override
        public ImmutableItemStack next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            currentSlot = slots[cursor++];

            return snapshot(handler.getStackInSlot(currentSlot));
        }

        @Override
        public boolean hasPrevious() {
            return cursor > 0;
        }

        @Override
        public ImmutableItemStack previous() {
            if (!hasPrevious()) {
                throw new NoSuchElementException();
            }

            currentSlot = slots[--cursor];

            return snapshot(handler.getStackInSlot(currentSlot));
        }

        @Override
        public int nextIndex() {
            return cursor;
        }

        @Override
        public int previousIndex() {
            return cursor - 1;
        }

        @Override
        public @Nullable ItemStack extract(int amount, boolean forced) {
            if (currentSlot < 0 || amount <= 0) {
                return null;
            }

            /*
             * forced is not equivalent to simulate.
             * IItemHandler has no forced extraction API, so use normal
             * extraction regardless of forced.
             */
            return handler.extractItem(currentSlot, amount, false);
        }

        @Override
        public int insert(ImmutableItemStack stack, boolean forced) {
            if (stack == null || stack.isEmpty()) {
                return 0;
            }

            if (currentSlot < 0 || slotStackLimit <= 0) {
                return stack.getStackSize();
            }

            ItemStack existing = handler.getStackInSlot(currentSlot);

            int currentCount = ItemHelpers.isEmpty(existing) ? 0 : ItemHelpers.getCount(existing);

            int slotLimit = Math.clamp(handler.getSlotLimit(currentSlot), 0, slotStackLimit);

            int available = slotLimit - currentCount;

            if (available <= 0) {
                return stack.getStackSize();
            }

            int offeredCount = Math.min(stack.getStackSize(), available);

            ItemStack offered = stack.toStack();
            ItemHelpers.setCount(offered, offeredCount);

            /*
             * The handler must not mutate the offered stack.
             * toStack() provides a separate stack.
             */
            ItemStack remainder = handler.insertItem(currentSlot, offered, simulate);

            if (ItemHelpers.isEmpty(remainder)) {
                return stack.getStackSize() - offeredCount;
            }

            int remainderCount = Math.clamp(ItemHelpers.getCount(remainder), 0, offeredCount);

            return stack.getStackSize() - offeredCount + remainderCount;
        }

        @Override
        public boolean rewind() {
            cursor = 0;
            currentSlot = -1;
            return true;
        }

        private static @Nullable ImmutableItemStack snapshot(@Nullable ItemStack stack) {
            if (ItemHelpers.isEmpty(stack)) {
                return null;
            }

            return new StackSnapshot(stack);
        }
    }

    /**
     * Immutable snapshot of an ItemStack.
     * The original stack returned by IItemHandler is never exposed.
     */
    private static final class StackSnapshot implements ImmutableItemStack {

        private final Item item;
        private final int meta;
        private final int count;
        private final NBTTagCompound tag;

        private StackSnapshot(ItemStack stack) {
            this.item = ItemHelpers.getItem(stack);
            this.meta = ItemHelpers.getStackMeta(stack);
            this.count = ItemHelpers.getCount(stack);

            NBTTagCompound originalTag = ItemHelpers.getTagCompound(stack);
            this.tag = originalTag == null ? null : (NBTTagCompound) originalTag.copy();
        }

        @Override
        public @NotNull Item getItem() {
            return item;
        }

        @Override
        public int getItemMeta() {
            return meta;
        }

        @Override
        public int getStackSize() {
            return count;
        }

        @Override
        public @Nullable NBTTagCompound getTag() {
            return tag == null ? null : (NBTTagCompound) tag.copy();
        }
    }
}
