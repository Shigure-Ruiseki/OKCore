package ruiseki.okcore.client.model.item.definition;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.model.item.ItemModelContext;
import ruiseki.okcore.client.model.item.property.ISelectItemModelProperty;

public final class SelectDefinition implements IDefinitionList {

    private final ISelectItemModelProperty property;
    private final Map<String, IDefinitionList> cases;
    private final IDefinitionList fallback;

    public SelectDefinition(ISelectItemModelProperty property, Map<String, IDefinitionList> cases,
        IDefinitionList fallback) {
        this.property = property;
        this.cases = Collections.unmodifiableMap(new HashMap<>(cases));
        this.fallback = fallback;
    }

    @Override
    public @NotNull UnbakedModel selectModel(ItemModelContext context) {
        final String value = property.get(context);

        final IDefinitionList definition = value == null ? null : cases.get(value);

        return (definition != null ? definition : fallback).selectModel(context);
    }

    public ISelectItemModelProperty property() {
        return property;
    }

    public Map<String, IDefinitionList> cases() {
        return cases;
    }

    public IDefinitionList fallback() {
        return fallback;
    }
}
