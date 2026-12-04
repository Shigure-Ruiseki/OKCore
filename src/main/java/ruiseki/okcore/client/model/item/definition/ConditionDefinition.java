package ruiseki.okcore.client.model.item.definition;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.model.item.ItemModelContext;
import ruiseki.okcore.client.model.item.property.IBooleanItemModelProperty;

public final class ConditionDefinition implements IDefinitionList {

    private final IBooleanItemModelProperty property;
    private final IDefinitionList onTrue;
    private final IDefinitionList onFalse;

    public ConditionDefinition(IBooleanItemModelProperty property, IDefinitionList onTrue, IDefinitionList onFalse) {
        this.property = property;
        this.onTrue = onTrue;
        this.onFalse = onFalse;
    }

    @Override
    public @NotNull UnbakedModel selectModel(ItemModelContext context) {
        return (property.get(context) ? onTrue : onFalse).selectModel(context);
    }

    public IBooleanItemModelProperty property() {
        return property;
    }

    public IDefinitionList onTrue() {
        return onTrue;
    }

    public IDefinitionList onFalse() {
        return onFalse;
    }
}
