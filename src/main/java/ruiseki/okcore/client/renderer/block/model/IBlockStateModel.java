package ruiseki.okcore.client.renderer.block.model;

import com.gtnewhorizon.gtnhlib.api.IBlockModelProvider;
import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;

public interface IBlockStateModel extends IBlockModelProvider {

    @Override
    default BakedModel getModel(BakedModelQuadContext context) {
        return ModelRegistry.getBakedModel(context);
    }
}
