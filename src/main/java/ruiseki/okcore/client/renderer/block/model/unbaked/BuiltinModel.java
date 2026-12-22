package ruiseki.okcore.client.renderer.block.model.unbaked;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;

import org.joml.Matrix4f;

import com.gtnewhorizon.gtnhlib.client.model.BakeData;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer.Position.ModelDisplay;
import com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc.ModelLoc;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.JSONModel;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel;

public class BuiltinModel extends JSONModel {

    private final ConcurrentMap<Matrix4f, BakedModel> bakedCache = new ConcurrentHashMap<>();

    private boolean generated;

    public BuiltinModel(JSONModel og) {
        super(og);

        if (og instanceof BuiltinModel model) {
            this.generated = model.generated;
        }
    }

    public boolean isGenerated() {
        return generated;
    }

    // ---------------------------------------------------------------------
    // Parent resolution
    // ---------------------------------------------------------------------

    @Override
    public JSONModel resolveParents(Function<ModelLoc, JSONModel> modelLoader) {
        if (parentId == null || parent != null) {
            return this;
        }

        // builtin/generated is a special model, not a JSON resource.
        if (isBuiltinGenerated(parentId)) {
            generated = true;
            return this;
        }

        this.parent = modelLoader.apply(parentId)
            .resolveParents(modelLoader);

        if (parent instanceof MissingModel) {
            return parent;
        }

        // Propagate generated state.
        if (!(parent instanceof BuiltinModel parentModel)) {
            throw new IllegalStateException(
                "Expected BuiltinModel parent, got: " + parent.getClass()
                    .getName());
        }

        // Propagate generated state.
        generated = parentModel.generated;

        // Inherit elements.
        if (this.elements.isEmpty()) {
            this.elements = parentModel.elements;
        }

        // Inherit render type.
        if (this.renderType == null) {
            this.renderType = parentModel.renderType;
        }

        // Inherit textures, prioritizing child mappings.
        for (Map.Entry<String, String> entry : parentModel.textures.entrySet()) {
            this.textures.putIfAbsent(entry.getKey(), entry.getValue());
        }

        // Flatten texture variables.
        boolean flat = false;
        final Map<String, String> tmp = new HashMap<>();

        while (!flat) {
            flat = true;
            tmp.clear();

            for (Map.Entry<String, String> entry : this.textures.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();

                if (this.textures.containsKey(value)) {
                    if (!key.equals(value)) {
                        tmp.put(key, this.textures.get(value));
                    } else {
                        tmp.put(key, "");
                    }

                    flat = false;
                } else {
                    tmp.put(key, value);
                }
            }

            this.textures.putAll(tmp);
        }

        // Inherit display settings.
        if (parentModel.display != null) {
            for (Map.Entry<Position, ModelDisplay> entry : parentModel.display.entrySet()) {
                this.display.putIfAbsent(entry.getKey(), entry.getValue());
            }
        }

        return this;
    }

    private boolean isBuiltinGenerated(ModelLoc id) {
        return "minecraft".equals(id.owner()) && "builtin/generated".equals(id.path());
    }

    // ---------------------------------------------------------------------
    // Baking
    // ---------------------------------------------------------------------

    @Override
    public BakedModel bake(BakeData data) {
        if (!generated) {
            return super.bake(data);
        }

        Matrix4f rotation = new Matrix4f(data.getAffineMatrix());

        return bakedCache.computeIfAbsent(
            rotation,
            key -> ItemLayerModel.bake(this.textures, this.display, this.useAO, this.renderType, key));
    }
}
