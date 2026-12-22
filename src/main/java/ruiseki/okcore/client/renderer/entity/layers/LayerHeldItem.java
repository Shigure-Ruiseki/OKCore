package ruiseki.okcore.client.renderer.entity.layers;

import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

public class LayerHeldItem implements ILayerRenderer<EntityLivingBase> {

    protected final RendererLivingEntity livingEntityRenderer;

    public LayerHeldItem(RendererLivingEntity livingEntityRenderer) {
        this.livingEntityRenderer = livingEntityRenderer;
    }

    @Override
    public void doRenderLayer(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount, float partialTicks,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        ItemStack mainHand = livingBase.getEquipmentInSlot(0);

    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
