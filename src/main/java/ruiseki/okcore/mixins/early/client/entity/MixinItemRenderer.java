
package ruiseki.okcore.mixins.early.client.entity;

import static net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.client.renderer.GlStateManager;
import ruiseki.okcore.client.renderer.block.model.ItemModelRenderer;
import ruiseki.okcore.client.renderer.item.IItemRendererExt;
import ruiseki.okcore.client.renderer.item.IItemRendererWithHand;
import ruiseki.okcore.client.renderer.item.ItemRenderHandContext;
import ruiseki.okcore.enums.EnumHand;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.helper.MathHelpers;
import ruiseki.okcore.helper.RenderHelpers;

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
        if (this.itemToRender == null) return;

        IItemRenderer customRenderer = MinecraftForgeClient.getItemRenderer(this.itemToRender, EQUIPPED_FIRST_PERSON);
        if (!(customRenderer instanceof ItemModelRenderer)) return;

        ci.cancel();
        this.okcore$renderModelInFirstPerson(partialTicks);
    }

    @Unique
    private void okcore$renderModelInFirstPerson(float partialTicks) {
        EntityClientPlayerMP clientPlayer = this.mc.thePlayer;
        float swingProgress = clientPlayer.getSwingProgress(partialTicks);
        float rotationPitch = clientPlayer.prevRotationPitch
            + (clientPlayer.rotationPitch - clientPlayer.prevRotationPitch) * partialTicks;
        float rotationYaw = clientPlayer.prevRotationYaw
            + (clientPlayer.rotationYaw - clientPlayer.prevRotationYaw) * partialTicks;

        this.okcore$rotateArroundXAndY(rotationPitch, rotationYaw);
        this.okcore$setLightmap();
        this.okcore$rotateArm(partialTicks);

        GlStateManager.enableRescaleNormal();

        float equippedProgress = 1.0F
            - (this.prevEquippedProgress + (this.equippedProgress - this.prevEquippedProgress) * partialTicks);

        try {
            this.okcore$renderItemInFirstPerson(
                clientPlayer,
                partialTicks,
                swingProgress,
                this.itemToRender,
                equippedProgress);
        } finally {
            GlStateManager.disableRescaleNormal();
            RenderHelper.disableStandardItemLighting();
        }
    }

    @Unique
    private void okcore$renderItemInFirstPerson(EntityClientPlayerMP player, float partialTicks, float swingProgress,
        ItemStack stack, float equippedProgress) {
        GlStateManager.pushMatrix();

        try {
            if (ItemHelpers.isEmpty(stack)) {
                if (!player.isInvisible()) {
                    RenderHelpers.renderArmFirstPerson(this.mc, equippedProgress, swingProgress);
                }
            } else if (ItemHelpers.getItem(stack) instanceof ItemMap) {
                // TODO support ItemMap
            } else {
                if (player.isUsingItem() && player.getItemInUseCount() > 0) {
                    EnumAction action = stack.getItemUseAction();
                    if (action == EnumAction.none) {
                        RenderHelpers.transformSideFirstPerson(equippedProgress);
                    } else if (action == EnumAction.eat || action == EnumAction.drink) {
                        RenderHelpers.transformEatFirstPerson(this.mc, partialTicks, stack);
                        RenderHelpers.transformSideFirstPerson(equippedProgress);
                    } else if (action == EnumAction.block) {
                        RenderHelpers.transformSideFirstPerson(equippedProgress);
                    } else if (action == EnumAction.bow) {
                        // TODO support ItemBow
                    }
                } else {
                    float f = -0.4F * MathHelper.sin(MathHelpers.sqrt(swingProgress) * (float) Math.PI);
                    float f1 = 0.2F * MathHelper.sin(MathHelpers.sqrt(swingProgress) * ((float) Math.PI * 2F));
                    float f2 = -0.2F * MathHelper.sin(swingProgress * (float) Math.PI);

                    GlStateManager.translate(f, f1, f2);
                    RenderHelpers.transformSideFirstPerson(equippedProgress);
                    RenderHelpers.transformFirstPerson(swingProgress);
                }

                if (ItemHelpers.getItem(stack)
                    .requiresMultipleRenderPasses()) {
                    this.renderItem(player, stack, 0, EQUIPPED_FIRST_PERSON);

                    for (int x = 1; x < ItemHelpers.getItem(stack)
                        .getRenderPasses(stack.getItemDamage()); x++) {
                        int color = ItemHelpers.getItem(stack)
                            .getColorFromItemStack(stack, x);
                        float red = (float) (color >> 16 & 255) / 255.0F;
                        float green = (float) (color >> 8 & 255) / 255.0F;
                        float blue = (float) (color & 255) / 255.0F;

                        GL11.glColor4f(red, green, blue, 1.0F);
                        this.renderItem(player, stack, x, EQUIPPED_FIRST_PERSON);
                    }

                    GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                } else {
                    this.renderItem(player, stack, 0, EQUIPPED_FIRST_PERSON);
                }
            }
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    @Unique
    private void okcore$rotateArroundXAndY(float angle, float angleY) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(angle, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(angleY, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    @Unique
    private void okcore$setLightmap() {
        EntityClientPlayerMP clientPlayer = this.mc.thePlayer;
        int i = this.mc.theWorld.getLightBrightnessForSkyBlocks(
            MathHelper.floor_double(clientPlayer.posX),
            MathHelper.floor_double(clientPlayer.posY),
            MathHelper.floor_double(clientPlayer.posZ),
            0);
        float f = (float) (i & 65535);
        float f1 = (float) (i >> 16);

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, f, f1);
    }

    @Unique
    private void okcore$rotateArm(float partialTicks) {
        EntityPlayerSP clientPlayer = this.mc.thePlayer;
        float f = clientPlayer.prevRenderArmPitch
            + (clientPlayer.renderArmPitch - clientPlayer.prevRenderArmPitch) * partialTicks;
        float f1 = clientPlayer.prevRenderArmYaw
            + (clientPlayer.renderArmYaw - clientPlayer.prevRenderArmYaw) * partialTicks;

        GlStateManager.rotate((clientPlayer.rotationPitch - f) * 0.1F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate((clientPlayer.rotationYaw - f1) * 0.1F, 0.0F, 1.0F, 0.0F);
    }
}
