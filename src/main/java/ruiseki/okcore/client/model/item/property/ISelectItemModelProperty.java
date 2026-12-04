package ruiseki.okcore.client.model.item.property;

import org.jetbrains.annotations.Nullable;

import ruiseki.okcore.client.model.item.ItemModelContext;

@FunctionalInterface
public interface ISelectItemModelProperty {

    @Nullable
    String get(ItemModelContext context);
}
