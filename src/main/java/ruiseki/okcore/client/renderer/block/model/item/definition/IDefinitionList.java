package ruiseki.okcore.client.renderer.block.model.item.definition;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;

public interface IDefinitionList {

    @NotNull
    UnbakedModel selectModel(ItemModelContext context);
}
