package ruiseki.okcore.mixins.early.client.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import ruiseki.okcore.client.renderer.entity.IRenderLivingBase;
import ruiseki.okcore.client.renderer.entity.layers.ILayerRenderer;
import ruiseki.okcore.event.client.render.AttackLayerRendererEvent;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(RendererLivingEntity.class)
public abstract class MixinRenderLivingEntity implements IRenderLivingBase {

    @Unique
    private final List<ILayerRenderer<?>> okcore$layerRenderers = new ArrayList<>();

    @Unique
    private boolean okcore$renderOutlines;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void okcore$attachLayers(CallbackInfo ci) {

        AttackLayerRendererEvent<?> event = new AttackLayerRendererEvent(
            this.getClass(),
            (RendererLivingEntity) (Object) this);
        MinecraftForge.EVENT_BUS.post(event);
        for (ILayerRenderer<?> layer : event.getLayers()) {
            this.okcore$addLayer(layer);
        }
    }

    @Unique
    @Override
    public void okcore$addLayer(ILayerRenderer<?> layer) {
        if (layer != null && !this.okcore$layerRenderers.contains(layer)) {
            this.okcore$layerRenderers.add(layer);
        }
    }

    @Unique
    @Override
    public void okcore$removeLayer(ILayerRenderer<?> layer) {
        this.okcore$layerRenderers.remove(layer);
    }

    @Unique
    @Override
    public List<ILayerRenderer<?>> okcore$getLayerRenderers() {
        return Collections.unmodifiableList(this.okcore$layerRenderers);
    }

    @Unique
    @Override
    public boolean okcore$shouldRenderOutlines() {
        return this.okcore$renderOutlines;
    }

    @Unique
    @Override
    public void okcore$setRenderOutlines(boolean renderOutlines) {
        this.okcore$renderOutlines = renderOutlines;
    }

    @Inject(
        method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;renderEquippedItems(Lnet/minecraft/entity/EntityLivingBase;F)V",
            shift = At.Shift.AFTER))
    private void okcore$renderLayers(EntityLivingBase livingBase, double x, double y, double z, float entityYaw,
        float partialTicks, CallbackInfo ci, @Local(ordinal = 0) float limbSwing,
        @Local(ordinal = 1, argsOnly = true) float limbSwingAmount, @Local(ordinal = 2) float ageInTicks,
        @Local(ordinal = 3) float netHeadYaw, @Local(ordinal = 4) float headPitch) {

        this.okcore$renderLayer(
            livingBase,
            limbSwing,
            limbSwingAmount,
            partialTicks,
            ageInTicks,
            netHeadYaw,
            headPitch,
            0.0625F);
    }
}
