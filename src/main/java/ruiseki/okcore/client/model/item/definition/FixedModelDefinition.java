package ruiseki.okcore.client.model.item.definition;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.model.item.ItemModelContext;

public final class FixedModelDefinition implements IDefinitionList {

    private final UnbakedModel model;

    public FixedModelDefinition(UnbakedModel model) {
        this.model = model;
    }

    @Override
    public @NotNull UnbakedModel selectModel(ItemModelContext context) {
        return model;
    }

    public UnbakedModel model() {
        return model;
    }
}
