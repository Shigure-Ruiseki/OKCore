package ruiseki.okcore.client.model.item.property;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;

public final class ItemModelProperties {

    private static final Map<ResourceLocation, IBooleanItemModelProperty> BOOLEAN = new HashMap<>();

    private static final Map<ResourceLocation, ISelectItemModelProperty> SELECT = new HashMap<>();

    private static final Map<ResourceLocation, IRangeDispatchItemModelProperty> RANGE = new HashMap<>();

    public static void registerBoolean(ResourceLocation id, IBooleanItemModelProperty property) {
        BOOLEAN.put(id, property);
    }

    public static void registerSelect(ResourceLocation id, ISelectItemModelProperty property) {
        SELECT.put(id, property);
    }

    public static void registerRange(ResourceLocation id, IRangeDispatchItemModelProperty property) {
        RANGE.put(id, property);
    }

    @Nullable
    public static IBooleanItemModelProperty getBoolean(ResourceLocation id) {
        return BOOLEAN.get(id);
    }

    @Nullable
    public static ISelectItemModelProperty getSelect(ResourceLocation id) {
        return SELECT.get(id);
    }

    @Nullable
    public static IRangeDispatchItemModelProperty getRange(ResourceLocation id) {
        return RANGE.get(id);
    }

    public static void load() {

    }
}
