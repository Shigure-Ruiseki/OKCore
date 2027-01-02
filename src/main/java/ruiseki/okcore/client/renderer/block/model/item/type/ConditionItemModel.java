package ruiseki.okcore.client.renderer.block.model.item.type;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.block.model.item.definition.IDefinitionList;
import ruiseki.okcore.client.renderer.block.model.item.property.IItemModelProperty;

public class ConditionItemModel implements IDefinitionList {

    private final IItemModelProperty<Boolean> property;
    private final IDefinitionList onTrue;
    private final IDefinitionList onFalse;

    public ConditionItemModel(IItemModelProperty<Boolean> property, IDefinitionList onTrue, IDefinitionList onFalse) {
        this.property = property;
        this.onTrue = onTrue;
        this.onFalse = onFalse;
    }

    @Override
    public @NotNull UnbakedModel selectModel(ItemModelContext context) {
        return (property.get(context) ? onTrue : onFalse).selectModel(context);
    }

    public IItemModelProperty<Boolean> property() {
        return property;
    }

    public IDefinitionList onTrue() {
        return onTrue;
    }

    public IDefinitionList onFalse() {
        return onFalse;
    }
}
