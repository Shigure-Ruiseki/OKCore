package ruiseki.okcore.client.renderer.entity.layers;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.client.renderer.GlStateManager;
import ruiseki.okcore.client.renderer.item.IItemRendererExt;
import ruiseki.okcore.enums.EnumHand;
import ruiseki.okcore.helper.ItemHelpers;

@SideOnly(Side.CLIENT)
public class LayerHeldItem implements ILayerRenderer<EntityLivingBase> {

    protected final RendererLivingEntity livingEntityRenderer;

    public LayerHeldItem(RendererLivingEntity livingEntityRenderer) {
        this.livingEntityRenderer = livingEntityRenderer;
    }

    @Override
    public void doRenderLayer(EntityLivingBase livingBase, float limbSwing, float limbSwingAmount, float partialTicks,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        ItemStack mainHand = livingBase.getEquipmentInSlot(0);
        if (!ItemHelpers.isEmpty(mainHand)) {
            GlStateManager.pushMatrix();

            if (this.livingEntityRenderer.mainModel.isChild) {
                GlStateManager.translate(0.0F, 0.75F, 0.0F);
                GlStateManager.scale(0.5F, 0.5F, 0.5F);
            }

            this.renderHeldItem(livingBase, mainHand, IItemRenderer.ItemRenderType.EQUIPPED);

            GlStateManager.popMatrix();
        }
    }

    protected void renderHeldItem(EntityLivingBase livingBase, ItemStack stack, IItemRenderer.ItemRenderType type) {
        if (!ItemHelpers.isEmpty(stack)) {
            GlStateManager.pushMatrix();

            if (livingBase.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
            }

            this.translateToHand();
            GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);

            GlStateManager.translate(1 / 16.0F, 0.125F, -0.625F);
            ((IItemRendererExt) this.livingEntityRenderer.renderManager.itemRenderer)
                .okcore$renderItemWithHand(livingBase, stack, 0, type, EnumHand.MAIN_HAND);
            GlStateManager.popMatrix();
        }
    }

    protected void translateToHand() {
        ((ModelBiped) this.livingEntityRenderer.mainModel).bipedRightArm.postRender(0.0625F);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
