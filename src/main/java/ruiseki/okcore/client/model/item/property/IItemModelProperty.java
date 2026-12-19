package ruiseki.okcore.client.model.item.property;

import ruiseki.okcore.client.model.item.ItemModelContext;

public interface IItemModelProperty<T> {

    boolean isValid(ItemModelContext context);

    T get(ItemModelContext context);
}
