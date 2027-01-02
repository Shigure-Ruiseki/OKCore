package ruiseki.okcore.client.renderer.block.model.item.definition;

import static com.gtnewhorizon.gtnhlib.client.model.unbaked.MissingModel.MISSING_MODEL;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.client.model.unbaked.UnbakedModel;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;

public class MissingDefinition implements IDefinitionList {

    public static final MissingDefinition MISSING_DEFINITION_LIST = new MissingDefinition();

    @Override
    public @NotNull UnbakedModel selectModel(ItemModelContext state) {
        return MISSING_MODEL;
    }
}
