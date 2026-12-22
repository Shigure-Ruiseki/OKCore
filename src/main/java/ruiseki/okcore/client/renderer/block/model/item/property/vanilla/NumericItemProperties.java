
package ruiseki.okcore.client.renderer.block.model.item.property.vanilla;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.property.IItemModelProperty;
import ruiseki.okcore.helper.EntityHelpers;
import ruiseki.okcore.helper.ItemHelpers;

public class NumericItemProperties {

    private NumericItemProperties() {}

    private static IItemModelProperty<Float> stackProperty(StackGetter getter) {
        return new IItemModelProperty<Float>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null && !ItemHelpers.isEmpty(context.getStack());
            }

            @Override
            public Float get(ItemModelContext context) {
                return getter.get(context.getStack());
            }
        };
    }

    private static IItemModelProperty<Float> contextProperty(ContextGetter getter) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null;
            }

            @Override
            public Float get(ItemModelContext context) {
                return getter.get(context);
            }
        };
    }

    private static IItemModelProperty<Float> entityProperty(EntityGetter getter) {
        return new IItemModelProperty<>() {

            @Override
            public boolean isValid(ItemModelContext context) {
                return context != null && context.getEntity() != null;
            }

            @Override
            public Float get(ItemModelContext context) {
                return getter.get(context.getEntity());
            }
        };
    }

    @FunctionalInterface
    private interface StackGetter {

        float get(ItemStack stack);
    }

    @FunctionalInterface
    private interface ContextGetter {

        float get(ItemModelContext context);
    }

    @FunctionalInterface
    private interface EntityGetter {

        float get(EntityLivingBase entity);
    }

    // ItemStack properties

    /** Current stack size. */
    public static final IItemModelProperty<Float> COUNT = stackProperty(ItemHelpers::getCount);

    /** Current damage value. */
    public static final IItemModelProperty<Float> DAMAGE = stackProperty(ItemStack::getItemDamage);

    /** Remaining durability ratio: 1 = full, 0 = broken. */
    public static final IItemModelProperty<Float> DURABILITY = stackProperty(stack -> {
        if (!stack.isItemStackDamageable()) {
            return 1.0F;
        }

        int max = stack.getMaxDamage();
        if (max <= 0) {
            return 1.0F;
        }

        return Math.max(0.0F, (float) (max - stack.getItemDamage()) / max);
    });

    /** Damage ratio: 0 = undamaged, 1 = fully damaged. */
    public static final IItemModelProperty<Float> DAMAGE_RATIO = stackProperty(stack -> {
        if (!stack.isItemStackDamageable()) {
            return 0.0F;
        }

        int max = stack.getMaxDamage();
        if (max <= 0) {
            return 0.0F;
        }

        return Math.min(1.0F, (float) stack.getItemDamage() / max);
    });

    /** Maximum durability of the item. */
    public static final IItemModelProperty<Float> MAX_DAMAGE = stackProperty(ItemStack::getMaxDamage);

    /** Current item metadata. */
    public static final IItemModelProperty<Float> METADATA = stackProperty(ItemStack::getItemDamage);

    // Entity properties

    /** Entity health. */
    public static final IItemModelProperty<Float> HEALTH = entityProperty(EntityLivingBase::getHealth);

    /** Entity maximum health. */
    public static final IItemModelProperty<Float> MAX_HEALTH = entityProperty(EntityLivingBase::getMaxHealth);

    /** Entity health ratio. */
    public static final IItemModelProperty<Float> HEALTH_RATIO = entityProperty(entity -> {
        float max = entity.getMaxHealth();
        return max > 0.0F ? entity.getHealth() / max : 0.0F;
    });

    /** Entity horizontal movement speed. */
    public static final IItemModelProperty<Float> MOVEMENT_SPEED = entityProperty(entity -> {
        double x = entity.posX - entity.prevPosX;
        double z = entity.posZ - entity.prevPosZ;
        return (float) Math.sqrt(x * x + z * z);
    });

    /** Entity yaw rotation in degrees. */
    public static final IItemModelProperty<Float> YAW = entityProperty(EntityHelpers::getRotationYaw);

    /** Entity pitch rotation in degrees. */
    public static final IItemModelProperty<Float> PITCH = entityProperty(EntityHelpers::getRotationPitch);

    /** Entity age in ticks. */
    public static final IItemModelProperty<Float> AGE = entityProperty(entity -> entity.ticksExisted);

    /** Entity air supply. */
    public static final IItemModelProperty<Float> AIR = entityProperty(EntityLivingBase::getAir);

    /** Entity maximum air supply. */
    public static final IItemModelProperty<Float> MAX_AIR = entityProperty(EntityLivingBase::getAir);

    // World properties

    /** World total time in ticks. */
    public static final IItemModelProperty<Float> WORLD_TIME = new IItemModelProperty<>() {

        @Override
        public boolean isValid(ItemModelContext context) {
            return context != null && context.getWorld() != null;
        }

        @Override
        public Float get(ItemModelContext context) {
            if (context == null || context.getWorld() == null) return 0f;
            return (float) context.getWorld()
                .getTotalWorldTime();
        }
    };

    /** World daytime in ticks, normalized to 0..24000. */
    public static final IItemModelProperty<Float> DAY_TIME = new IItemModelProperty<>() {

        @Override
        public boolean isValid(ItemModelContext context) {
            return context != null && context.getWorld() != null;
        }

        @Override
        public Float get(ItemModelContext context) {
            if (context == null || context.getWorld() == null) return 0f;
            return (float) (context.getWorld()
                .getWorldTime() % 24000L);
        }
    };

    /** Render context ordinal. */
    public static final IItemModelProperty<Float> RENDER_TYPE = contextProperty(context -> {
        IItemRenderer.ItemRenderType type = context.getType();
        return type == null ? -1.0F : (float) type.ordinal();
    });
}
