
package ruiseki.okcore.mixins.early.client.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.client.renderer.item.IItemRendererExt;
import ruiseki.okcore.client.renderer.item.IItemRendererExtended;
import ruiseki.okcore.client.renderer.item.ItemRenderContext;
import ruiseki.okcore.enums.DisplayPosition;
import ruiseki.okcore.event.gui.ItemRenderEvent;
import ruiseki.okcore.helper.RenderHelpers;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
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
    public void okcore$renderItem(EntityLivingBase entity, ItemStack stack, int renderPass, DisplayPosition position) {
        IItemRenderer renderer = RenderHelpers.getItemRenderer(stack, position);

        if (renderer instanceof IItemRendererExtended withHand) {
            ItemRenderContext.State previous = ItemRenderContext.INSTANCE.push(withHand, position);

            try {
                this.renderItem(entity, stack, renderPass, DisplayPosition.toRenderType(position));
            } finally {
                ItemRenderContext.INSTANCE.restore(previous);
            }
        } else {
            IItemRenderer.ItemRenderType type = DisplayPosition.toRenderType(position);

            if (type != null) {
                this.renderItem(entity, stack, renderPass, type);
            }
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
