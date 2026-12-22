package ruiseki.okcore.client.renderer.block.model.item.property;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;

import ruiseki.okcore.client.renderer.block.model.item.property.vanilla.BooleanItemProperties;
import ruiseki.okcore.client.renderer.block.model.item.property.vanilla.NumericItemProperties;

public final class ItemModelProperties {

    private static final Map<String, IItemModelProperty<Boolean>> BOOLEAN = new HashMap<>();

    private static final Map<String, IItemModelProperty<String>> STRING = new HashMap<>();

    private static final Map<String, IItemModelProperty<Float>> NUMBER = new HashMap<>();

    public static void registerBoolean(String id, IItemModelProperty<Boolean> property) {
        BOOLEAN.put(id, property);
    }

    public static void registerBoolean(ResourceLocation id, IItemModelProperty<Boolean> property) {
        registerBoolean(id.toString(), property);
    }

    public static void registerString(String id, IItemModelProperty<String> property) {
        STRING.put(id, property);
    }

    public static void registerString(ResourceLocation id, IItemModelProperty<String> property) {
        registerString(id.toString(), property);
    }

    public static void registerNumber(String id, IItemModelProperty<Float> property) {
        NUMBER.put(id, property);
    }

    public static void registerRange(ResourceLocation id, IItemModelProperty<Float> property) {
        registerNumber(id.toString(), property);
    }

    @Nullable
    public static IItemModelProperty<Boolean> getBoolean(ResourceLocation id) {
        return BOOLEAN.get(id.toString());
    }

    @Nullable
    public static IItemModelProperty<String> getString(ResourceLocation id) {
        return STRING.get(id.toString());
    }

    @Nullable
    public static IItemModelProperty<Float> getNumber(ResourceLocation id) {
        return NUMBER.get(id.toString());
    }

    public static void load() {

        // Boolean
        registerBoolean("damageable", BooleanItemProperties.DAMAGEABLE);
        registerBoolean("damaged", BooleanItemProperties.DAMAGED);
        registerBoolean("enchanted", BooleanItemProperties.ENCHANTED);
        registerBoolean("has_tag", BooleanItemProperties.HAS_TAG);
        registerBoolean("has_display_name", BooleanItemProperties.HAS_DISPLAY_NAME);
        registerBoolean("has_effect", BooleanItemProperties.HAS_EFFECT);
        registerBoolean("stackable", BooleanItemProperties.STACKABLE);
        registerBoolean("has_subtypes", BooleanItemProperties.HAS_SUBTYPES);

        // Boolean Entity
        registerBoolean("entity_present", BooleanItemProperties.ENTITY_PRESENT);
        registerBoolean("world_present", BooleanItemProperties.WORLD_PRESENT);
        registerBoolean("held", BooleanItemProperties.HELD);
        registerBoolean("using_item", BooleanItemProperties.USING_ITEM);

        // Boolean World
        registerBoolean("in_hand", BooleanItemProperties.IN_HAND);
        registerBoolean("in_first_person", BooleanItemProperties.IN_FIRST_PERSON);
        registerBoolean("in_inventory", BooleanItemProperties.IN_INVENTORY);
        registerBoolean("in_entity", BooleanItemProperties.IN_ENTITY);

        // Number Stack
        registerNumber("count", NumericItemProperties.COUNT);
        registerNumber("damage", NumericItemProperties.DAMAGE);
        registerNumber("durability", NumericItemProperties.DURABILITY);
        registerNumber("damage_ratio", NumericItemProperties.DAMAGE_RATIO);
        registerNumber("max_damage", NumericItemProperties.MAX_DAMAGE);
        registerNumber("metadata", NumericItemProperties.METADATA);

        // Number Entity
        registerNumber("health", NumericItemProperties.HEALTH);
        registerNumber("max_health", NumericItemProperties.MAX_HEALTH);
        registerNumber("health_ratio", NumericItemProperties.HEALTH_RATIO);
        registerNumber("movement_speed", NumericItemProperties.MOVEMENT_SPEED);
        registerNumber("yaw", NumericItemProperties.YAW);
        registerNumber("pitch", NumericItemProperties.PITCH);
        registerNumber("age", NumericItemProperties.AGE);
        registerNumber("air", NumericItemProperties.AIR);
        registerNumber("max_air", NumericItemProperties.MAX_AIR);

        // Number World
        registerNumber("world_time", NumericItemProperties.WORLD_TIME);
        registerNumber("day_time", NumericItemProperties.DAY_TIME);
        registerNumber("render_type", NumericItemProperties.RENDER_TYPE);
    }
}
