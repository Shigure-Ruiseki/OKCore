package ruiseki.okcore.mixins.early.client.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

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
import ruiseki.okcore.event.client.render.RenderLayerEvent;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(RendererLivingEntity.class)
public abstract class MixinRenderLivingEntity implements IRenderLivingBase {

    @Unique
    private List<ILayerRenderer<?>> okcore$layerRenderers;

    @Unique
    private boolean okcore$renderOutlines;

    @Unique
    private Set<ILayerRenderer<?>> okcore$renderableLayers;

    @Unique
    private boolean okcore$layerRenderStatePrepared;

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
    private List<ILayerRenderer<?>> okcore$getOrCreateLayerRenderers() {
        if (this.okcore$layerRenderers == null) {
            this.okcore$layerRenderers = new ArrayList<>();
        }
        return this.okcore$layerRenderers;
    }

    @Unique
    private Set<ILayerRenderer<?>> okcore$getOrCreateRenderableLayers() {
        if (this.okcore$renderableLayers == null) {
            this.okcore$renderableLayers = Collections.newSetFromMap(new IdentityHashMap<>());
        }
        return this.okcore$renderableLayers;
    }

    @Unique
    @Override
    public void okcore$addLayer(ILayerRenderer<?> layer) {
        List<ILayerRenderer<?>> layers = this.okcore$getOrCreateLayerRenderers();
        if (layer != null && !layers.contains(layer)) {
            layers.add(layer);
        }
    }

    @Unique
    @Override
    public void okcore$removeLayer(ILayerRenderer<?> layer) {
        this.okcore$getOrCreateLayerRenderers()
            .remove(layer);
    }

    @Unique
    @Override
    public List<ILayerRenderer<?>> okcore$getLayerRenderers() {
        return Collections.unmodifiableList(this.okcore$getOrCreateLayerRenderers());
    }

    @Unique
    @Override
    public void okcore$prepareLayerRender(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scaleIn) {
        Set<ILayerRenderer<?>> renderableLayers = this.okcore$getOrCreateRenderableLayers();
        renderableLayers.clear();
        this.okcore$layerRenderStatePrepared = true;

        for (ILayerRenderer<?> layer : this.okcore$getOrCreateLayerRenderers()) {
            RenderLayerEvent event = new RenderLayerEvent(
                layer,
                livingBase,
                limbSwing,
                limbSwingAmount,
                partialTicks,
                ageInTicks,
                netHeadYaw,
                headPitch,
                scaleIn);
            if (!MinecraftForge.EVENT_BUS.post(event)) {
                renderableLayers.add(layer);
            }
        }
    }

    @Unique
    @Override
    public boolean okcore$shouldRenderLayer(ILayerRenderer<?> layer) {
        return !this.okcore$layerRenderStatePrepared || this.okcore$getOrCreateRenderableLayers()
            .contains(layer);
    }

    @Unique
    @Override
    public void okcore$cancelLayers(Class<?> layerType) {
        if (!this.okcore$layerRenderStatePrepared) {
            return;
        }

        this.okcore$getOrCreateRenderableLayers()
            .removeIf(layerType::isInstance);
    }

    @Unique
    @Override
    public void okcore$clearLayerRenderState() {
        this.okcore$layerRenderStatePrepared = false;
        this.okcore$getOrCreateRenderableLayers()
            .clear();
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
            shift = At.Shift.BEFORE))
    private void okcore$prepareLayers(EntityLivingBase livingBase, double x, double y, double z, float entityYaw,
        float partialTicks, CallbackInfo ci, @Local(ordinal = 0) float limbSwing,
        @Local(ordinal = 1, argsOnly = true) float limbSwingAmount, @Local(ordinal = 2) float ageInTicks,
        @Local(ordinal = 3) float netHeadYaw, @Local(ordinal = 4) float headPitch) {

        this.okcore$prepareLayerRender(
            livingBase,
            limbSwing,
            limbSwingAmount,
            partialTicks,
            ageInTicks,
            netHeadYaw,
            headPitch,
            0.0625F);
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
