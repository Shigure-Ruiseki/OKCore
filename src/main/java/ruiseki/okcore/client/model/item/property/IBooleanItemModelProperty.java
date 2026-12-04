package ruiseki.okcore.client.model.item.property;

import ruiseki.okcore.client.model.item.ItemModelContext;

@FunctionalInterface
public interface IBooleanItemModelProperty {

    boolean get(ItemModelContext context);
}
