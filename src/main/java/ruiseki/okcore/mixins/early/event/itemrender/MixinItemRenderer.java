package ruiseki.okcore.mixins.early.event.itemrender;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.event.gui.ItemRenderEvent;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer {

    @Shadow
    private RenderBlocks renderBlocksIr;

    @Inject(
        method = "renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;ILnet/minecraftforge/client/IItemRenderer$ItemRenderType;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void okcore$renderItem(EntityLivingBase entity, ItemStack stack, int pass,
        IItemRenderer.ItemRenderType type, CallbackInfo ci) {
        ItemRenderEvent.Render event = new ItemRenderEvent.Render(type, stack, entity, this.renderBlocksIr);
        if (MinecraftForge.EVENT_BUS.post(event)) {
            ci.cancel();
        }
    }
}
