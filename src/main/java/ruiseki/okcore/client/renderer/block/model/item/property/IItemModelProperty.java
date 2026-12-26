package ruiseki.okcore.client.renderer.block.model.item.property;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;

public interface IItemModelProperty<T> {

    boolean isValid(ItemModelContext context);

    T get(ItemModelContext context);
}
