package ruiseki.okcore.client.model.item.type;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.model.item.ItemModelContext;
import ruiseki.okcore.client.model.item.definition.IDefinitionList;

public class ModelItemModel implements IDefinitionList {

    private final UnbakedModel model;

    public ModelItemModel(UnbakedModel model) {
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
