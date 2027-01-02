package ruiseki.okcore.modcompat.backhand.client.renderer.entity.layers;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.client.renderer.GlStateManager;
import ruiseki.okcore.client.renderer.entity.layers.ILayerRenderer;
import ruiseki.okcore.enums.DisplayPosition;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.helper.RenderHelpers;
import ruiseki.okcore.modcompat.backhand.helpers.BackhandHelpers;

@SideOnly(Side.CLIENT)
public class LayerOffhandItem implements ILayerRenderer<EntityPlayer> {

    protected final RenderPlayer livingEntityRenderer;

    public LayerOffhandItem(RenderPlayer livingEntityRenderer) {
        this.livingEntityRenderer = livingEntityRenderer;
    }

    @Override
    public void doRenderLayer(EntityPlayer livingBase, float limbSwing, float limbSwingAmount, float partialTicks,
        float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        ItemStack offhand = BackhandHelpers.getOffhandItem(livingBase);
        if (!ItemHelpers.isEmpty(offhand, false)) {
            GlStateManager.pushMatrix();

            if (this.livingEntityRenderer.mainModel.isChild) {
                GlStateManager.translate(0.0F, 0.75F, 0.0F);
                GlStateManager.scale(0.5F, 0.5F, 0.5F);
            }

            this.renderHeldItem(livingBase, offhand, DisplayPosition.THIRD_PERSON_LEFT_HAND);

            GlStateManager.popMatrix();
        }
    }

    protected void renderHeldItem(EntityLivingBase livingBase, ItemStack stack, DisplayPosition type) {
        if (!ItemHelpers.isEmpty(stack)) {
            GlStateManager.pushMatrix();

            if (livingBase.isSneaking()) {
                GlStateManager.translate(0.0F, 0.2F, 0.0F);
            }

            this.translateToHand();
            GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);

            GlStateManager.translate(-1 / 16.0F, 0.125F, -0.625F);
            RenderHelpers
                .renderItemWithPass(this.livingEntityRenderer.renderManager.itemRenderer, livingBase, stack, type);
            GlStateManager.popMatrix();
        }
    }

    protected void translateToHand() {
        ((ModelBiped) this.livingEntityRenderer.mainModel).bipedLeftArm.postRender(0.0625F);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
