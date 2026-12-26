package ruiseki.okcore.client.renderer.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import ruiseki.okcore.enums.DisplayPosition;

public interface IItemRendererExt {

    void okcore$renderItem(EntityLivingBase entity, ItemStack stack, int renderPass, DisplayPosition position);
}
