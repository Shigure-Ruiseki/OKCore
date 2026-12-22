package ruiseki.okcore.client.renderer.block.model.item.type;

import java.util.Map;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.definition.IDefinitionList;
import ruiseki.okcore.client.renderer.block.model.item.property.IItemModelProperty;

public class SelectItemModel implements IDefinitionList {

    private final IItemModelProperty<String> property;
    private final Map<String, IDefinitionList> cases;
    private final IDefinitionList fallback;

    public SelectItemModel(@NotNull IItemModelProperty<String> property, @NotNull Map<String, IDefinitionList> cases,
        @NotNull IDefinitionList fallback) {
        this.property = property;
        this.cases = Map.copyOf(cases);
        this.fallback = fallback;
    }

    @Override
    public @NotNull UnbakedModel selectModel(@NotNull ItemModelContext context) {
        final String value = property.get(context);
        final IDefinitionList definition = value == null ? fallback : cases.getOrDefault(value, fallback);

        return definition.selectModel(context);
    }

    public IItemModelProperty<String> property() {
        return property;
    }

    public Map<String, IDefinitionList> cases() {
        return cases;
    }

    public IDefinitionList fallback() {
        return fallback;
    }
}
