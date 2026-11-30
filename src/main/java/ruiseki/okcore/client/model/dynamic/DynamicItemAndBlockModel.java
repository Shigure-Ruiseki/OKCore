package ruiseki.okcore.client.model.dynamic;

import java.util.List;

import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadView;

public abstract class DynamicItemAndBlockModel extends DynamicBaseModel {

    private final boolean factory;
    private final boolean item;

    protected DynamicItemAndBlockModel(boolean factory, boolean item) {
        this.factory = factory;
        this.item = item;
    }

    protected boolean isItemStack() {
        return item;
    }

    /**
     * Returns the general quads when no dynamic model is available.
     */
    protected abstract List<ModelQuadView> getGeneralQuads(BakedModelQuadContext context);

    /**
     * Creates or selects a model for block rendering.
     */
    protected abstract BakedModel handleBlockState(BakedModelQuadContext.World context);

    /**
     * Creates or selects a model for item rendering.
     */
    protected abstract BakedModel handleItemState(BakedModelQuadContext.Item context);

    @Override
    public List<ModelQuadView> getQuads(BakedModelQuadContext context) {
        if (factory) {
            BakedModel bakedModel = null;
            if (item && context instanceof BakedModelQuadContext.Item itemContext) {
                bakedModel = handleItemState(itemContext);
            }
            if (!item && context instanceof BakedModelQuadContext.World worldContext) {
                bakedModel = handleBlockState(worldContext);
            }
            if (bakedModel != null) {
                return bakedModel.getQuads(context);
            }
        }

        return this.getGeneralQuads(context);
    }
}
