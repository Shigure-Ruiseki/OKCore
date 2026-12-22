package ruiseki.okcore.client.renderer.block.model.item.property.vanilla;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.property.IItemModelProperty;
import ruiseki.okcore.helper.Helpers;
import ruiseki.okcore.helper.ItemHelpers;

public class StringItemProperties {

    private StringItemProperties() {}

    private static IItemModelProperty<String> stackProperty(StackGetter getter) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null && context.getStack() != null;
            }

            @Override
            public String get(ItemModelContext context) {
                return getter.get(context.getStack());
            }
        };
    }

    private static IItemModelProperty<String> entityProperty(EntityGetter getter) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null && context.getEntity() != null;
            }

            @Override
            public String get(ItemModelContext context) {
                return getter.get(context.getEntity());
            }
        };
    }

    private static IItemModelProperty<String> contextProperty(ContextGetter getter) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null;
            }

            @Override
            public String get(ItemModelContext context) {
                return getter.get(context);
            }
        };
    }

    @FunctionalInterface
    private interface StackGetter {

        String get(ItemStack stack);
    }

    @FunctionalInterface
    private interface EntityGetter {

        String get(EntityLivingBase entity);
    }

    @FunctionalInterface
    private interface ContextGetter {

        String get(ItemModelContext context);
    }

    // Item properties

    /** Item registry name, for example minecraft:iron_ingot. */
    public static final IItemModelProperty<String> ITEM_ID = stackProperty(stack -> {
        if (ItemHelpers.isEmpty(stack)) return "";
        return Helpers.getLocation(stack)
            .toString();
    });

    /** Item registry domain. */
    public static final IItemModelProperty<String> REGISTRY_DOMAIN = stackProperty(stack -> {
        ResourceLocation id = Helpers.getLocation(stack);
        return id == null ? "" : id.getResourceDomain();
    });

    /** Item registry path. */
    public static final IItemModelProperty<String> REGISTRY_PATH = stackProperty(stack -> {
        ResourceLocation id = Helpers.getLocation(stack);
        return id == null ? "" : id.getResourcePath();
    });

    /** Item unlocalized name. */
    public static final IItemModelProperty<String> UNLOCALIZED_NAME = stackProperty(
        stack -> stack.getItem()
            .getUnlocalizedName());

    /** ItemStack display name. */
    public static final IItemModelProperty<String> DISPLAY_NAME = stackProperty(ItemStack::getDisplayName);

    /** Item tooltip display name. */
    public static final IItemModelProperty<String> ITEM_UNLOCALIZED_NAME = stackProperty(
        stack -> stack.getItem()
            .getUnlocalizedName(stack));

    // Render context properties

    /** Item render type name. */
    public static final IItemModelProperty<String> RENDER_TYPE = contextProperty(context -> {
        IItemRenderer.ItemRenderType type = context.getType();
        return type == null ? ""
            : type.name()
                .toLowerCase(java.util.Locale.ROOT);
    });

    // Entity properties

    /** Entity class simple name. */
    public static final IItemModelProperty<String> ENTITY_NAME = entityProperty(
        entity -> entity.getClass()
            .getSimpleName());

    /** Entity UUID. */
    public static final IItemModelProperty<String> ENTITY_UUID = entityProperty(
        entity -> entity.getUniqueID()
            .toString());

    /** Entity facing direction based on yaw and pitch. */
    public static final IItemModelProperty<String> ENTITY_FACING = entityProperty(entity -> {
        if (Math.abs(entity.rotationPitch) > 45.0F) {
            return entity.rotationPitch < 0.0F ? "up" : "down";
        }

        float yaw = entity.rotationYaw % 360.0F;
        if (yaw < 0.0F) yaw += 360.0F;

        if (yaw >= 315.0F || yaw < 45.0F) return "south";
        if (yaw < 135.0F) return "west";
        if (yaw < 225.0F) return "north";
        return "east";
    });
}
