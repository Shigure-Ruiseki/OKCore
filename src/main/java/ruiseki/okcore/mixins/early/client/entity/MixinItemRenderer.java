
package ruiseki.okcore.mixins.early.client.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.client.renderer.item.IItemRendererExt;
import ruiseki.okcore.client.renderer.item.IItemRendererWithHand;
import ruiseki.okcore.client.renderer.item.ItemRenderHandContext;
import ruiseki.okcore.enums.EnumHand;
import ruiseki.okcore.event.gui.ItemRenderEvent;

@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer implements IItemRendererExt {

    @Shadow
    private ItemStack itemToRender;

    @Shadow
    private Minecraft mc;

    @Shadow
    private float prevEquippedProgress;

    @Shadow
    private float equippedProgress;

    @Shadow(remap = false)
    public abstract void renderItem(EntityLivingBase entity, ItemStack stack, int pass,
        IItemRenderer.ItemRenderType type);

    @Override
    public void okcore$renderItemWithHand(EntityLivingBase entity, ItemStack stack, int renderPass,
        IItemRenderer.ItemRenderType type, EnumHand hand) {
        if (MinecraftForgeClient.getItemRenderer(stack, type) instanceof IItemRendererWithHand withHand) {
            try {
                ItemRenderHandContext.INSTANCE.set(withHand, hand);
                this.renderItem(entity, stack, renderPass, type);
            } finally {
                ItemRenderHandContext.INSTANCE.reset();
            }
        } else {
            this.renderItem(entity, stack, renderPass, type);
        }
    }

    @Inject(method = "renderItemInFirstPerson(F)V", at = @At("HEAD"), cancellable = true)
    private void okcore$renderItemInFirstPerson(float partialTicks, CallbackInfo ci) {
        ItemRenderEvent.RenderFirstPerson event = new ItemRenderEvent.RenderFirstPerson(
            this.itemToRender,
            this.mc,
            partialTicks,
            this.prevEquippedProgress,
            this.equippedProgress);

        if (MinecraftForge.EVENT_BUS.post(event)) {
            ci.cancel();
        }
    }

}
