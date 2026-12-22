package ruiseki.okcore.client.renderer.block.model.item.property.vanilla;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.property.IItemModelProperty;
import ruiseki.okcore.helper.ItemHelpers;

public class BooleanItemProperties {

    private BooleanItemProperties() {}

    private static IItemModelProperty<Boolean> stackProperty(StackPredicate predicate) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null && !ItemHelpers.isEmpty(context.getStack());
            }

            @Override
            public Boolean get(ItemModelContext context) {
                return predicate.test(context.getStack());
            }
        };
    }

    private static IItemModelProperty<Boolean> contextProperty(ContextPredicate predicate) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null;
            }

            @Override
            public Boolean get(ItemModelContext context) {
                return predicate.test(context);
            }
        };
    }

    @FunctionalInterface
    private interface StackPredicate {

        boolean test(ItemStack stack);
    }

    @FunctionalInterface
    private interface ContextPredicate {

        boolean test(ItemModelContext context);
    }

    // ItemStack properties

    /** Whether this stack can take durability damage. */
    public static final IItemModelProperty<Boolean> DAMAGEABLE = stackProperty(ItemStack::isItemStackDamageable);

    /** Whether this stack has taken durability damage. */
    public static final IItemModelProperty<Boolean> DAMAGED = stackProperty(ItemStack::isItemDamaged);

    /** Whether this stack has enchantments. */
    public static final IItemModelProperty<Boolean> ENCHANTED = stackProperty(ItemStack::isItemEnchanted);

    /** Whether this stack contains an NBT tag compound. */
    public static final IItemModelProperty<Boolean> HAS_TAG = stackProperty(ItemStack::hasTagCompound);

    /** Whether this stack has a custom display name. */
    public static final IItemModelProperty<Boolean> HAS_DISPLAY_NAME = stackProperty(ItemStack::hasDisplayName);

    /** Whether this stack should render the enchantment glint. */
    public static final IItemModelProperty<Boolean> HAS_EFFECT = stackProperty(ItemStack::hasEffect);

    /** Whether this stack can be stacked. */
    public static final IItemModelProperty<Boolean> STACKABLE = stackProperty(ItemStack::isStackable);

    /** Whether this item uses metadata as subtypes. */
    public static final IItemModelProperty<Boolean> HAS_SUBTYPES = stackProperty(ItemStack::getHasSubtypes);

    // Entity properties

    /** Whether an entity is available in the rendering context. */
    public static final IItemModelProperty<Boolean> ENTITY_PRESENT = contextProperty(
        context -> context.getEntity() != null);

    /** Whether a world is available in the rendering context. */
    public static final IItemModelProperty<Boolean> WORLD_PRESENT = contextProperty(
        context -> context.getWorld() != null);

    /**
     * Whether the rendered stack is the entity's currently held stack.
     * Only valid when an entity is available.
     */
    public static final IItemModelProperty<Boolean> HELD = new IItemModelProperty<>() {

        @Override
        public boolean isValid(ItemModelContext context) {
            return context != null && context.getStack() != null && context.getEntity() != null;
        }

        @Override
        public Boolean get(ItemModelContext context) {
            if (context == null || context.getEntity() == null) return false;
            ItemStack held = context.getEntity()
                .getHeldItem();
            return !ItemHelpers.isEmpty(held) && ItemHelpers.areItemsEqual(context.getStack(), held);
        }
    };

    /**
     * Whether the player is currently using this exact stack.
     * Only valid for EntityPlayer.
     */
    public static final IItemModelProperty<Boolean> USING_ITEM = new IItemModelProperty<>() {

        @Override
        public boolean isValid(ItemModelContext context) {
            return context != null && context.getStack() != null && context.getEntity() instanceof EntityPlayer;
        }

        @Override
        public Boolean get(ItemModelContext context) {
            EntityPlayer player = (EntityPlayer) context.getEntity();

            if (player == null) return false;
            if (!player.isUsingItem()) return false;

            ItemStack active = player.getItemInUse();

            return active != null && ItemHelpers.areItemsEqual(context.getStack(), active);
        }
    };

    // Render context properties

    /** Whether the item is rendered in either equipped render mode. */
    public static final IItemModelProperty<Boolean> IN_HAND = contextProperty(
        context -> context.getType() == IItemRenderer.ItemRenderType.EQUIPPED
            || context.getType() == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON);

    /** Whether the item is rendered in first person. */
    public static final IItemModelProperty<Boolean> IN_FIRST_PERSON = contextProperty(
        context -> context.getType() == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON);

    /** Whether the item is rendered in inventory GUI. */
    public static final IItemModelProperty<Boolean> IN_INVENTORY = contextProperty(
        context -> context.getType() == IItemRenderer.ItemRenderType.INVENTORY);

    /** Whether the item is rendered as an entity in the world. */
    public static final IItemModelProperty<Boolean> IN_ENTITY = contextProperty(
        context -> context.getType() == IItemRenderer.ItemRenderType.ENTITY);
}
