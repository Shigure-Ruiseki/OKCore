package ruiseki.okcore.client.renderer.item;

import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import ruiseki.okcore.enums.EnumHand;

public interface IItemRendererWithHand extends IItemRenderer {

    void renderItem(ItemRenderType type, ItemStack item, EnumHand hand, Object... data);

    @Override
    default void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        renderItem(type, item, ItemRenderHandContext.INSTANCE.getHand(), data);
    }
}
