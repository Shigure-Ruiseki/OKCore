package ruiseki.okcore.item;

import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;

import ruiseki.okcore.client.renderer.block.model.ItemModelRegistry;
import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;

/**
 * Marks items that should be considered for custom item renderer registration.
 *
 * <p>
 * Marked items are scanned during model initialization and may receive
 * a custom item renderer when a corresponding model is available.
 * </p>
 *
 * <p>
 * Resource pack support may extend this registration mechanism in the future.
 * </p>
 */
public interface IItemModelInfo {

    default BakedModel getModel(ItemModelContext context) {
        return ItemModelRegistry.getBakedModel(context);
    }
}
