package ruiseki.okcore.client.model.item.type;

import java.util.List;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.model.item.ItemModelContext;
import ruiseki.okcore.client.model.item.definition.IDefinitionList;
import ruiseki.okcore.client.model.unbaked.CompositeUnbaked;

public class CompositeItemModel implements IDefinitionList {

    private final List<IDefinitionList> models;

    public CompositeItemModel(@NotNull List<IDefinitionList> models) {
        if (models.isEmpty()) {
            throw new IllegalArgumentException("CompositeItemModel requires at least one model");
        }

        this.models = List.copyOf(models);
    }

    @Override
    public @NotNull UnbakedModel selectModel(@NotNull ItemModelContext context) {
        List<UnbakedModel> selected = models.stream()
            .map(model -> model.selectModel(context))
            .toList();

        return new CompositeUnbaked(selected);
    }

    public List<IDefinitionList> getModels() {
        return models;
    }
}
