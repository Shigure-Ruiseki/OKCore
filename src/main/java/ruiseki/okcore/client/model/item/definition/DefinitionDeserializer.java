
package ruiseki.okcore.client.model.item.definition;

import static com.gtnewhorizon.gtnhlib.client.model.JSONVariant.weightedVariant;
import static com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc.ModelLoc.fromStr;
import static ruiseki.okcore.helper.GsonHelpers.*;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.gtnewhorizon.gtnhlib.client.model.JSONVariant;
import com.gtnewhorizon.gtnhlib.client.model.Weighted;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import ruiseki.okcore.client.model.item.property.IBooleanItemModelProperty;
import ruiseki.okcore.client.model.item.property.IRangeDispatchItemModelProperty;
import ruiseki.okcore.client.model.item.property.ISelectItemModelProperty;
import ruiseki.okcore.client.model.item.property.ItemModelProperties;
import ruiseki.okcore.client.model.unbaked.MonopartDough;

public class DefinitionDeserializer implements JsonDeserializer<IDefinitionList> {

    @Override
    public IDefinitionList deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
        throws JsonParseException {
        return parseDefinition(convertToJsonObject(json, "client item definition"));
    }

    private IDefinitionList parseDefinition(JsonObject root) {
        final String type = getAsString(root, "type");

        return switch (type) {
            case "minecraft:model" -> loadModel(root);
            case "minecraft:condition" -> loadCondition(root);
            case "minecraft:select" -> loadSelect(root);
            case "minecraft:range_dispatch" -> loadRangeDispatch(root);
            default -> throw new JsonParseException("Unknown item model type: " + type);
        };
    }

    private IDefinitionList loadModel(JsonObject root) {
        final String model = getAsString(root, "model");

        final ObjectList<Weighted<JSONVariant>> variants = new ObjectArrayList<>(1);
        variants.add(weightedVariant(fromStr(model), 0, 0, false, 1));

        return new FixedModelDefinition(new MonopartDough(variants));
    }

    private IDefinitionList loadCondition(JsonObject root) {
        final IBooleanItemModelProperty property = loadBooleanProperty(root);

        final IDefinitionList onTrue = loadDefinition(root, "on_true");
        final IDefinitionList onFalse = loadDefinition(root, "on_false");

        return new ConditionDefinition(property, onTrue, onFalse);
    }

    private IDefinitionList loadSelect(JsonObject root) {
        final ISelectItemModelProperty property = loadSelectProperty(root);
        final JsonArray array = getAsJsonArray(root, "cases");

        final Map<String, IDefinitionList> cases = new HashMap<>();

        for (JsonElement element : array) {
            final JsonObject entry = convertToJsonObject(element, "select case");
            final IDefinitionList definition = loadDefinition(entry, "model");

            final JsonElement when = entry.get("when");

            if (when == null) {
                throw new JsonParseException("Missing required field: when");
            }

            if (when.isJsonPrimitive() && when.getAsJsonPrimitive()
                .isString()) {
                addSelectCase(cases, when.getAsString(), definition);
            } else if (when.isJsonArray()) {
                for (JsonElement value : when.getAsJsonArray()) {
                    if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive()
                        .isString()) {
                        throw new JsonParseException("Select case values must be strings");
                    }

                    addSelectCase(cases, value.getAsString(), definition);
                }
            } else {
                throw new JsonParseException("Select 'when' must be a string or string array");
            }
        }

        final IDefinitionList fallback = root.has("fallback") ? loadDefinition(root, "fallback")
            : MissingDefinition.MISSING_DEFINITION_LIST;

        return new SelectDefinition(property, cases, fallback);
    }

    private void addSelectCase(Map<String, IDefinitionList> cases, String value, IDefinitionList definition) {
        if (cases.putIfAbsent(value, definition) != null) {
            throw new JsonParseException("Duplicate select value: " + value);
        }
    }

    private IDefinitionList loadRangeDispatch(JsonObject root) {
        final IRangeDispatchItemModelProperty property = loadRangeProperty(root);
        final float scale = root.has("scale") ? getAsFloat(root, "scale") : 1.0F;

        final JsonArray array = getAsJsonArray(root, "entries");
        final List<RangeDispatchDefinition.Entry> entries = new ArrayList<>(array.size());

        for (JsonElement element : array) {
            final JsonObject entry = convertToJsonObject(element, "range dispatch entry");

            final float threshold = getAsFloat(entry, "threshold");
            final IDefinitionList definition = loadDefinition(entry, "model");

            entries.add(new RangeDispatchDefinition.Entry(threshold, definition));
        }

        final IDefinitionList fallback = root.has("fallback") ? loadDefinition(root, "fallback")
            : MissingDefinition.MISSING_DEFINITION_LIST;

        return new RangeDispatchDefinition(property, scale, entries, fallback);
    }

    private IBooleanItemModelProperty loadBooleanProperty(JsonObject root) {
        final ResourceLocation id = new ResourceLocation(getAsString(root, "property"));
        final IBooleanItemModelProperty property = ItemModelProperties.getBoolean(id);

        if (property == null) {
            throw new JsonParseException("Unknown boolean item model property: " + id);
        }

        return property;
    }

    private ISelectItemModelProperty loadSelectProperty(JsonObject root) {
        final ResourceLocation id = new ResourceLocation(getAsString(root, "property"));
        final ISelectItemModelProperty property = ItemModelProperties.getSelect(id);

        if (property == null) {
            throw new JsonParseException("Unknown select item model property: " + id);
        }

        return property;
    }

    private IRangeDispatchItemModelProperty loadRangeProperty(JsonObject root) {
        final ResourceLocation id = new ResourceLocation(getAsString(root, "property"));
        final IRangeDispatchItemModelProperty property = ItemModelProperties.getRange(id);

        if (property == null) {
            throw new JsonParseException("Unknown range item model property: " + id);
        }

        return property;
    }

    private IDefinitionList loadDefinition(JsonObject root, String key) {
        return parseDefinition(getAsJsonObject(root, key));
    }
}
