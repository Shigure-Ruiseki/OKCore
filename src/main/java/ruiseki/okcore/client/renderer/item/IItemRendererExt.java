package ruiseki.okcore.client.renderer.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import ruiseki.okcore.enums.EnumHand;

public interface IItemRendererExt {

    void okcore$renderItemWithHand(EntityLivingBase entity, ItemStack stack, int renderPass,
        IItemRenderer.ItemRenderType type, EnumHand hand);

    default void okcore$renderItemWithHand(EntityLivingBase entity, ItemStack stack, int renderPass, EnumHand hand) {
        this.okcore$renderItemWithHand(entity, stack, renderPass, IItemRenderer.ItemRenderType.EQUIPPED, hand);
    }

}
