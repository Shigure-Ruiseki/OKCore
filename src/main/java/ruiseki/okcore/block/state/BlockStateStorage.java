package ruiseki.okcore.block.state;

import java.util.function.BiConsumer;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.jetbrains.annotations.Nullable;

import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;

public class BlockStateStorage {

    /**
     * Stores states by local position within an ExtendedBlockStorage section.
     */
    private final Short2ObjectOpenHashMap<IBlockState> blockStates = new Short2ObjectOpenHashMap<>();
    private NBTTagList unresolvedLegacyEntries = new NBTTagList();
    private NBTTagList unresolvedNumberedEntries = new NBTTagList();
    private NBTTagList unresolvedLegacyEntries = new NBTTagList();
    private NBTTagList unresolvedNumberedEntries = new NBTTagList();

    /**
     * Packs local section coordinates into a 12-bit index.
     *
     * Layout:
     * Y: bits 8-11
     * Z: bits 4-7
     * X: bits 0-3
     */
    public static short pack(int x, int y, int z) {
        x &= 0xF;
        y &= 0xF;
        z &= 0xF;

        return (short) (y << 8 | z << 4 | x);
    }

    public static int unpackX(int l) {
        return l & 0xF;
    }

    public static int unpackY(int l) {
        return l >> 8 & 0xF;
    }

    public static int unpackZ(int l) {
        return l >> 4 & 0xF;
    }

    public boolean hasState(int rx, int ry, int rz) {
        return blockStates.containsKey(pack(rx, ry, rz));
    }

    public @Nullable IBlockState getBlockState(BlockPos pos) {
        return this.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    public @Nullable IBlockState getBlockState(int rx, int ry, int rz) {
        return blockStates.get(pack(rx, ry, rz));
    }

    public void setBlockState(BlockPos pos, @Nullable IBlockState state) {
        this.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state);
    }

    public static boolean shouldStore(@Nullable IBlockState state) {
        if (state == null || state.equals(BlockStateHelpers.getAirState())) return false;
        if (state instanceof BlockState blockState) {
            return blockState.hasListedProperties() && !blockState.hasDefaultListedProperties();
        }
        return !state.getPropertyKeys()
            .isEmpty();
    }

    public void setBlockState(int rx, int ry, int rz, @Nullable IBlockState state) {
        if ((rx & ~0xF) != 0 || (ry & ~0xF) != 0 || (rz & ~0xF) != 0) {
            throw new IllegalArgumentException("BlockState coordinates must be in range 0..15");
        }

        short packed = pack(rx, ry, rz);
        if (!shouldStore(state)) {
            removeUnresolvedAt(packed);
            blockStates.remove(packed);
            return;
        }

        if (!(state.getBlock() instanceof IBlockStateNative)) {
            throw new IllegalArgumentException("BlockState must belong to an IBlockStateNative block");
        }

        removeUnresolvedAt(packed);
        removeUnresolvedAt(packed);
        blockStates.put(packed, state);
    }

    public void forEach(BiConsumer<? super Short, ? super IBlockState> action) {
        this.blockStates.forEach(action);
    }

    public boolean isEmpty() {
        return blockStates.isEmpty() && unresolvedLegacyEntries.tagCount() == 0
            && unresolvedNumberedEntries.tagCount() == 0;
    }

    public void addUnresolvedEntry(boolean numbered, NBTTagCompound entry) {
        NBTTagList target = numbered ? unresolvedNumberedEntries : unresolvedLegacyEntries;
        target.appendTag((NBTTagCompound) entry.copy());
    }

    public NBTTagList copyUnresolvedLegacyEntries() {
        return copyList(unresolvedLegacyEntries);
    }

    public NBTTagList copyUnresolvedNumberedEntries() {
        return copyList(unresolvedNumberedEntries);
    }

    private static NBTTagList copyList(NBTTagList source) {
        NBTTagList copy = new NBTTagList();
        for (int i = 0; i < source.tagCount(); i++) {
            copy.appendTag((NBTTagCompound) source.getCompoundTagAt(i).copy());
        }
        return copy;
    }

    private void removeUnresolvedAt(short loc) {
        unresolvedLegacyEntries = removeLocation(unresolvedLegacyEntries, loc);
        unresolvedNumberedEntries = removeLocation(unresolvedNumberedEntries, loc);
    }

    private static NBTTagList removeLocation(NBTTagList source, short loc) {
        NBTTagList filtered = new NBTTagList();
        for (int i = 0; i < source.tagCount(); i++) {
            NBTTagCompound entry = source.getCompoundTagAt(i);
            if (entry.getShort("loc") != loc) filtered.appendTag((NBTTagCompound) entry.copy());
        }
        return filtered;
    }

    public int size() {
        return blockStates.size();
    }

    public void clear() {
        blockStates.clear();
        unresolvedLegacyEntries = new NBTTagList();
        unresolvedNumberedEntries = new NBTTagList();
    }

    public static @Nullable BlockStateStorage getStorage(ExtendedBlockStorage ebs, boolean createIfMissing) {
        if (ebs == null) return null;
        if (!(ebs instanceof IBlockStateEBS stateEBS)) return null;

        BlockStateStorage storage = stateEBS.okcore$getBlockStateStorage();

        if (createIfMissing && storage == null) {
            storage = new BlockStateStorage();
            stateEBS.okcore$setBlockStateStorage(storage);
            return storage;
        }

        return storage;
    }

    public static boolean removeStorage(ExtendedBlockStorage ebs) {
        if (ebs == null) return false;
        if (!(ebs instanceof IBlockStateEBS stateEBS)) return false;

        if (stateEBS.okcore$getBlockStateStorage() == null) {
            return false;
        }

        stateEBS.okcore$setBlockStateStorage(null);
        return true;
    }

    public BlockStateStorage copy() {
        BlockStateStorage copy = new BlockStateStorage();
        copy.blockStates.putAll(this.blockStates);
        copy.unresolvedLegacyEntries = copyList(this.unresolvedLegacyEntries);
        copy.unresolvedNumberedEntries = copyList(this.unresolvedNumberedEntries);
        return copy;
    }
}
