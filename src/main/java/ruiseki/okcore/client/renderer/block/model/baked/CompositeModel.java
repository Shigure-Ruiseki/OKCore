package ruiseki.okcore.client.renderer.block.model.baked;

import java.util.List;

import net.minecraft.util.IIcon;

import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadView;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;

public final class CompositeModel implements BakedModel {

    private final ObjectList<BakedModel> models;

    public CompositeModel(ObjectList<BakedModel> models) {
        if (models.isEmpty()) {
            throw new IllegalArgumentException("CompositeModel requires at least one model");
        }

        this.models = new ObjectArrayList<>(models);
    }

    @Override
    public List<ModelQuadView> getQuads(BakedModelQuadContext context) {
        final var quads = new ObjectArrayList<ModelQuadView>();

        for (var model : models) {
            quads.addAll(model.getQuads(context));
        }

        return quads;
    }

    @Override
    public ModelDeserializer.Position.ModelDisplay getDisplay(ModelDeserializer.Position pos,
        BakedModelQuadContext context) {
        return models.getFirst()
            .getDisplay(pos, context);
    }

    @Override
    public IIcon getParticle(BakedModelQuadContext context) {
        return models.getFirst()
            .getParticle(context);
    }

    public ObjectList<BakedModel> models() {
        return models;
    }
}
