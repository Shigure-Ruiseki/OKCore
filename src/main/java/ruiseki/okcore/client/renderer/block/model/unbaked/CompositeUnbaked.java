package ruiseki.okcore.client.renderer.block.model.unbaked;

import java.util.List;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.BakeData;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import ruiseki.okcore.client.renderer.block.model.baked.CompositeModel;

public final class CompositeUnbaked implements UnbakedModel {

    private final ObjectList<UnbakedModel> models;

    public CompositeUnbaked(@NotNull List<UnbakedModel> models) {
        if (models.isEmpty()) {
            throw new IllegalArgumentException("CompositeUnbakedModel requires at least one model");
        }

        this.models = new ObjectArrayList<>(models);
    }

    public @NotNull ObjectList<UnbakedModel> getModels() {
        return models;
    }

    @Override
    public BakedModel bake(BakeData data) {
        final var bread = new ObjectArrayList<BakedModel>(models.size());

        for (var model : models) {
            bread.add(model.bake(data));
        }

        if (bread.size() == 1) {
            return bread.getFirst();
        }

        return new CompositeModel(bread);
    }
}
