package ruiseki.okcore.client.renderer.item;

import net.minecraft.item.ItemStack;

public abstract class ItemRendererBase implements IItemRendererWithHand {

    @Override
    public final void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        IItemRendererWithHand.super.renderItem(type, item, data);
    }
}
