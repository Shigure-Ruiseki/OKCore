package ruiseki.okcore.client.renderer.entity.layers;

import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public interface ILayerRenderer<E extends EntityLivingBase> {

    void doRenderLayer(E livingBase, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
        float netHeadYaw, float headPitch, float scale);

    @SuppressWarnings("unchecked")
    default void doRenderLayerUnchecked(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount,
        float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        doRenderLayer(
            (E) livingBase,
            limbSwing,
            limbSwingAmount,
            partialTicks,
            ageInTicks,
            netHeadYaw,
            headPitch,
            scale);
    }

    boolean shouldCombineTextures();
}
