package ruiseki.okcore.client.model.item.property;

import ruiseki.okcore.client.model.item.ItemModelContext;

@FunctionalInterface
public interface IRangeDispatchItemModelProperty {

    float get(ItemModelContext context);
}
