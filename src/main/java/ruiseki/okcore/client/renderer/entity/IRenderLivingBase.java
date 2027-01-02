package ruiseki.okcore.client.renderer.entity;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;

import ruiseki.okcore.client.renderer.GlStateManager;
import ruiseki.okcore.client.renderer.entity.layers.ILayerRenderer;

public interface IRenderLivingBase {

    default void okcore$addLayer(ILayerRenderer<?> layer) {}

    default void okcore$removeLayer(ILayerRenderer<?> layer) {}

    default List<ILayerRenderer<?>> okcore$getLayerRenderers() {
        return Collections.emptyList();
    }

    default void okcore$prepareLayerRender(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scaleIn) {}

    default boolean okcore$shouldRenderLayer(ILayerRenderer<?> layer) {
        return true;
    }

    default void okcore$cancelLayers(Class<?> layerType) {}

    default void okcore$clearLayerRenderState() {}

    default boolean okcore$shouldRenderOutlines() {
        return false;
    }

    default void okcore$setRenderOutlines(boolean renderOutlines) {}

    default int okcore$getOutlineColor(EntityLivingBase livingBase) {
        return 0xFFFFFFFF;
    }

    default void okcore$renderLayer(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scaleIn) {
        boolean renderOutlines = this.okcore$shouldRenderOutlines();

        boolean scoreTeamColor = false;
        if (renderOutlines) {
            scoreTeamColor = this.okcore$setScoreTeamColor(livingBase);
            GlStateManager.enableOutlineMode(this.okcore$getOutlineColor(livingBase));
        }

        try {
            for (ILayerRenderer<?> layer : this.okcore$getLayerRenderers()) {
                if (!this.okcore$shouldRenderLayer(layer)) {
                    continue;
                }

                boolean flag = layer.shouldCombineTextures();

                if (flag && !renderOutlines) {
                    this.okcore$setBrightness(livingBase, partialTicks);
                }

                try {
                    layer.doRenderLayerUnchecked(
                        livingBase,
                        limbSwing,
                        limbSwingAmount,
                        partialTicks,
                        ageInTicks,
                        netHeadYaw,
                        headPitch,
                        scaleIn);
                } finally {
                    if (flag && !renderOutlines) {
                        this.okcore$unsetBrightness();
                    }
                }
            }
        } finally {
            this.okcore$clearLayerRenderState();

            if (renderOutlines) {
                GlStateManager.disableOutlineMode();
                if (scoreTeamColor) {
                    this.okcore$unsetScoreTeamColor();
                }
            }
        }
    }

    default void okcore$setBrightness(EntityLivingBase livingBase, float partialTicks) {
        float f = livingBase.getBrightness(partialTicks);

        if (livingBase.hurtTime > 0 || livingBase.deathTime > 0) {
            GlStateManager.color(f, 0.0F, 0.0F, 0.4F);
        }
    }

    default void okcore$unsetBrightness() {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    default boolean okcore$setScoreTeamColor(EntityLivingBase entityLivingBaseIn) {
        GlStateManager.disableLighting();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        return true;
    }

    default void okcore$unsetScoreTeamColor() {
        GlStateManager.enableLighting();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.enableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }

}
