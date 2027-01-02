package ruiseki.okcore.helper;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ruiseki.okcore.client.renderer.GlStateManager;
import ruiseki.okcore.client.renderer.item.IItemRendererExt;
import ruiseki.okcore.client.renderer.item.IItemRendererExtended;
import ruiseki.okcore.client.renderer.item.ItemRenderContext;
import ruiseki.okcore.enums.DisplayPosition;

/**
 * A helper for rendering.
 *
 * @author rubensworks
 * @implNote OKCore helper method.
 */
@SideOnly(Side.CLIENT)
public class RenderHelpers {

    private static final Random rand = new Random();

    /**
     * Bind a texture to the rendering engine.
     */
    public static void bindTexture(ResourceLocation texture) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
    }

    /**
     * Draw the given text with the given scale.
     *
     * @param fontRenderer The font renderer
     * @param string       The string to draw
     * @param x            The center X
     * @param y            The center Y
     * @param scale        The scale to render the string by.
     * @param color        The color to draw
     * @param dropShadow   If a shadow should be rendered.
     */
    public static void drawScaledString(FontRenderer fontRenderer, String string, int x, int y, float scale, int color,
        boolean dropShadow) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1.0f);
        fontRenderer.drawString(string, 0, 0, color, dropShadow);
        GlStateManager.popMatrix();
    }

    /**
     * Draw the given text and scale it to the max width.
     *
     * @param fontRenderer The font renderer
     * @param string       The string to draw
     * @param x            The center X
     * @param y            The center Y
     * @param maxWidth     The maximum width to scale to
     * @param color        The color to draw
     */
    public static void drawScaledCenteredString(FontRenderer fontRenderer, String string, int x, int y, int maxWidth,
        int color) {
        drawScaledCenteredString(fontRenderer, string, x, y, maxWidth, 1.0F, maxWidth, color);
    }

    /**
     * Draw the given text and scale it to the max width.
     * The given string may already be scaled and its width must be passed in that case.
     *
     * @param fontRenderer  The font renderer
     * @param string        The string to draw
     * @param x             The center X
     * @param y             The center Y
     * @param width         The scaled width
     * @param originalScale The original scale
     * @param maxWidth      The maximum width to scale to
     * @param color         The color to draw
     */
    public static void drawScaledCenteredString(FontRenderer fontRenderer, String string, int x, int y, int width,
        float originalScale, int maxWidth, int color) {
        float originalWidth = fontRenderer.getStringWidth(string) * originalScale;
        float scale = Math.min(originalScale, maxWidth / originalWidth * originalScale);
        drawScaledCenteredString(fontRenderer, string, x, y, width, scale, color);
    }

    /**
     * Draw the given text with the given width and desired scale.
     *
     * @param fontRenderer The font renderer
     * @param string       The string to draw
     * @param x            The center X
     * @param y            The center Y
     * @param width        The scaled width
     * @param scale        The desired scale
     * @param color        The color to draw
     */
    public static void drawScaledCenteredString(FontRenderer fontRenderer, String string, int x, int y, int width,
        float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, scale, 1.0f);
        int titleLength = fontRenderer.getStringWidth(string);
        int titleHeight = fontRenderer.FONT_HEIGHT;
        fontRenderer.drawString(
            string,
            Math.round((x + width / 2) / scale - titleLength / 2f),
            Math.round(y / scale - titleHeight / 2f),
            color);
        GlStateManager.popMatrix();
    }

    /**
     * A custom way of spawning block hit effects .
     */
    public static void addBlockHitEffects(World world, Block block, int meta, int x, int y, int z,
        ForgeDirection side) {
        if (block.getRenderType() != -1) {
            float f = 0.1F;
            double d0 = (double) x
                + rand.nextDouble() * (block.getBlockBoundsMaxX() - block.getBlockBoundsMinX() - (double) (f * 2.0F))
                + (double) f
                + block.getBlockBoundsMinX();
            double d1 = (double) y
                + rand.nextDouble() * (block.getBlockBoundsMaxY() - block.getBlockBoundsMinY() - (double) (f * 2.0F))
                + (double) f
                + block.getBlockBoundsMinY();
            double d2 = (double) z
                + rand.nextDouble() * (block.getBlockBoundsMaxZ() - block.getBlockBoundsMinZ() - (double) (f * 2.0F))
                + (double) f
                + block.getBlockBoundsMinZ();

            if (side == ForgeDirection.DOWN) d1 = (double) y + block.getBlockBoundsMinY() - (double) f;
            if (side == ForgeDirection.UP) d1 = (double) y + block.getBlockBoundsMaxY() + (double) f;
            if (side == ForgeDirection.NORTH) d2 = (double) z + block.getBlockBoundsMinZ() - (double) f;
            if (side == ForgeDirection.SOUTH) d2 = (double) z + block.getBlockBoundsMaxZ() + (double) f;
            if (side == ForgeDirection.WEST) d0 = (double) x + block.getBlockBoundsMinX() - (double) f;
            if (side == ForgeDirection.EAST) d0 = (double) x + block.getBlockBoundsMaxX() + (double) f;

            EntityFX fx = new EntityDiggingFX(world, d0, d1, d2, 0.0D, 0.0D, 0.0D, block, meta);
            Minecraft.getMinecraft().effectRenderer.addEffect(fx);
        }
    }

    /**
     * Render the given item in the 3D world
     */
    public static void renderItem(World world, ItemStack itemStack, double x, double y, double z) {
        if (itemStack != null) {
            GL11.glPushMatrix();
            EntityItem entityitem = new EntityItem(world, 0.0D, 0.0D, 0.0D, itemStack);
            entityitem.hoverStart = 0.0F;

            RenderItem.renderInFrame = true;
            RenderManager.instance.renderEntityWithPosYaw(entityitem, x, y, z, 0.0F, 0.0F);
            RenderItem.renderInFrame = false;
            GL11.glPopMatrix();
        }
    }

    /**
     * Get the default icon from a block.
     */
    public static IIcon getBlockIcon(Block block) {
        // 2 is usually the North/Front side, 0 is default metadata
        return block.getIcon(2, 0);
    }

    /**
     * Get the icon of a fluid.
     */
    public static IIcon getFluidIcon(Fluid fluid, ForgeDirection side) {
        return getFluidIcon(new FluidStack(fluid, 1000), side);
    }

    /**
     * Get the icon of a fluid.
     */
    public static IIcon getFluidIcon(FluidStack fluid, ForgeDirection side) {
        if (fluid == null || fluid.getFluid() == null) return Blocks.water.getIcon(side.ordinal(), 0);

        IIcon icon = fluid.getFluid()
            .getIcon(fluid);
        if (icon == null) {
            icon = fluid.getFluid()
                .getIcon();
        }

        if (icon == null) {
            Block block = fluid.getFluid()
                .getBlock();
            if (block != null) {
                icon = block.getIcon(0, 0);
            } else {
                icon = Blocks.water.getIcon(0, 0);
            }
        }
        return icon;
    }

    /**
     * Prepare a GL context for rendering fluids.
     */
    public static void renderFluidContext(FluidStack fluid, double x, double y, double z, IFluidContextRender render) {
        if (fluid != null && fluid.amount > 0) {
            GL11.glPushMatrix();

            // Make sure both sides are rendered
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);

            // Correct color & lighting
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            // Set to current relative player location
            GL11.glTranslated(x, y, z);

            // Bind block texture map
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);

            render.renderFluid(fluid);

            // Reset states
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
        }
    }

    public static void renderTileFluidContext(final FluidStack fluid, final double x, final double y, final double z,
        final TileEntity tile, final IFluidContextRender render) {
        renderFluidContext(fluid, x, y, z, render);
    }

    /**
     * Get the fluid color.
     */
    public static Triple<Float, Float, Float> getFluidVertexBufferColor(FluidStack fluidStack) {
        int color = fluidStack.getFluid()
            .getColor(fluidStack);
        return Helpers.intToRGB(color);
    }

    /**
     * Get fluid color as Integer.
     */
    public static int getFluidColor(FluidStack fluidStack) {
        Triple<Float, Float, Float> colorParts = Helpers.intToRGB(
            fluidStack.getFluid()
                .getColor(fluidStack));
        return Helpers.RGBAToInt(
            (int) (colorParts.getRight() * 255),
            (int) (colorParts.getMiddle() * 255),
            (int) (colorParts.getLeft() * 255),
            255);
    }

    /**
     * Check if a point is inside a region.
     *
     * @param left   Left-top corner x
     * @param top    Left-top corner y
     * @param width  The width
     * @param height The height
     * @param pointX The point x
     * @param pointY The point y
     * @return If the point is inside the region.
     */
    public static boolean isPointInRegion(int left, int top, int width, int height, int pointX, int pointY) {
        return pointX >= left && pointX < left + width && pointY >= top && pointY < top + height;
    }

    /**
     * Check if a point is inside a region.
     *
     * @param region The region.
     * @param point  The point.
     * @return If the point is inside the region.
     */
    public static boolean isPointInRegion(Rectangle region, Point point) {
        return isPointInRegion(region.x, region.y, region.width, region.height, point.x, point.y);
    }

    /**
     * Check if a point is inside a button's region.
     *
     * @param button The button.
     * @param pointX The point x
     * @param pointY The point y
     * @return If the point is inside the button's region.
     */
    public static boolean isPointInButton(GuiButton button, int pointX, int pointY) {
        return isPointInRegion(button.xPosition, button.yPosition, button.width, button.height, pointX, pointY);
    }

    /**
     * Runnable for {@link RenderHelpers#renderFluidContext(FluidStack, double, double, double, IFluidContextRender)}.
     *
     * @author rubensworks
     */
    public static interface IFluidContextRender {

        /**
         * Render the fluid.
         *
         * @param fluid The fluid stack.
         */
        public void renderFluid(FluidStack fluid);
    }

    @Nullable
    public static IItemRenderer getItemRenderer(ItemStack item, DisplayPosition position) {

        IItemRenderer renderer = MinecraftForgeClient.customItemRenderers.get(item.getItem());
        if (renderer instanceof IItemRendererExtended positionedRenderer) {
            return positionedRenderer.handleRenderType(item, position) ? renderer : null;
        }

        if (renderer != null) {
            IItemRenderer.ItemRenderType type = DisplayPosition.toRenderType(position);
            return type != null && renderer.handleRenderType(item, type) ? renderer : null;
        }

        return null;
    }

    public static void renderModelInFirstPerson(ItemStack stack, float partialTicks, Minecraft mc,
        float prevEquippedProgress, float equippedProgress) {
        EntityClientPlayerMP clientPlayer = mc.thePlayer;
        float swingProgress = clientPlayer.getSwingProgress(partialTicks);
        float rotationPitch = clientPlayer.prevRotationPitch
            + (clientPlayer.rotationPitch - clientPlayer.prevRotationPitch) * partialTicks;
        float rotationYaw = clientPlayer.prevRotationYaw
            + (clientPlayer.rotationYaw - clientPlayer.prevRotationYaw) * partialTicks;

        rotateArroundXAndY(rotationPitch, rotationYaw);
        setLightmap(mc);
        rotateArm(mc, partialTicks);

        GlStateManager.enableRescaleNormal();

        float equippedProgress1 = 1.0F
            - (prevEquippedProgress + (equippedProgress - prevEquippedProgress) * partialTicks);

        try {
            renderItemInFirstPerson(clientPlayer, partialTicks, swingProgress, stack, equippedProgress1, mc);
        } finally {
            GlStateManager.disableRescaleNormal();
            RenderHelper.disableStandardItemLighting();
        }
    }

    public static void renderItemInFirstPerson(EntityClientPlayerMP player, float partialTicks, float swingProgress,
        ItemStack stack, float equippedProgress, Minecraft mc) {
        GlStateManager.pushMatrix();

        try {
            if (ItemHelpers.isEmpty(stack)) {
                if (!player.isInvisible()) {
                    RenderHelpers.renderArmFirstPerson(mc, equippedProgress, swingProgress);
                }
            } else if (ItemHelpers.getItem(stack) instanceof ItemMap) {
                // TODO support ItemMap
            } else {
                if (player.isUsingItem() && player.getItemInUseCount() > 0) {
                    EnumAction action = stack.getItemUseAction();
                    if (action == EnumAction.none) {
                        RenderHelpers.transformSideFirstPerson(equippedProgress);
                    } else if (action == EnumAction.eat || action == EnumAction.drink) {
                        RenderHelpers.transformEatFirstPerson(mc, partialTicks, stack);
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

                // Backhand handle it own
                renderItemWithPass(
                    RenderManager.instance.itemRenderer,
                    player,
                    stack,
                    DisplayPosition.FIRST_PERSON_RIGHT_HAND);
            }
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    public static void renderItemWithPass(ItemRenderer renderer, EntityLivingBase livingBase, ItemStack stack,
        DisplayPosition position) {
        if (ItemHelpers.isEmpty(stack)) return;

        ItemRenderContext.State previous = null;
        try {
            if (getItemRenderer(stack, position) instanceof IItemRendererExtended withHand) {
                previous = ItemRenderContext.INSTANCE.push(withHand, position);
                if (ItemHelpers.getItem(stack)
                    .requiresMultipleRenderPasses()) {
                    ((IItemRendererExt) renderer).okcore$renderItem(livingBase, stack, 0, position);

                    for (int x = 1; x < ItemHelpers.getItem(stack)
                        .getRenderPasses(stack.getItemDamage()); x++) {
                        int color = ItemHelpers.getItem(stack)
                            .getColorFromItemStack(stack, x);
                        float red = (float) (color >> 16 & 255) / 255.0F;
                        float green = (float) (color >> 8 & 255) / 255.0F;
                        float blue = (float) (color & 255) / 255.0F;

                        GL11.glColor4f(red, green, blue, 1.0F);
                        ((IItemRendererExt) renderer).okcore$renderItem(livingBase, stack, x, position);
                    }

                    GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                } else {
                    ((IItemRendererExt) renderer).okcore$renderItem(livingBase, stack, 0, position);
                }
            }
        } finally {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            if (previous != null) {
                ItemRenderContext.INSTANCE.restore(previous);
            }
        }
    }

    public static void rotateArroundXAndY(float angle, float angleY) {
        GlStateManager.pushMatrix();
        GlStateManager.rotate(angle, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(angleY, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    public static void setLightmap(Minecraft mc) {
        EntityClientPlayerMP clientPlayer = mc.thePlayer;
        int i = mc.theWorld.getLightBrightnessForSkyBlocks(
            MathHelper.floor_double(clientPlayer.posX),
            MathHelper.floor_double(clientPlayer.posY),
            MathHelper.floor_double(clientPlayer.posZ),
            0);
        float f = (float) (i & 65535);
        float f1 = (float) (i >> 16);

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, f, f1);
    }

    public static void rotateArm(Minecraft mc, float partialTicks) {
        EntityPlayerSP clientPlayer = mc.thePlayer;
        float f = clientPlayer.prevRenderArmPitch
            + (clientPlayer.renderArmPitch - clientPlayer.prevRenderArmPitch) * partialTicks;
        float f1 = clientPlayer.prevRenderArmYaw
            + (clientPlayer.renderArmYaw - clientPlayer.prevRenderArmYaw) * partialTicks;

        GlStateManager.rotate((clientPlayer.rotationPitch - f) * 0.1F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate((clientPlayer.rotationYaw - f1) * 0.1F, 0.0F, 1.0F, 0.0F);
    }

    public static void renderArmFirstPerson(Minecraft mc, float equippedProgress, float swingProgress) {
        float handSide = 1.0F;
        float swingSqrt = MathHelpers.sqrt(swingProgress);
        float swingTranslateX = -0.3F * MathHelpers.sin(swingSqrt * (float) Math.PI);
        float swingTranslateY = 0.4F * MathHelpers.sin(swingSqrt * ((float) Math.PI * 2F));
        float swingTranslateZ = -0.4F * MathHelpers.sin(swingProgress * (float) Math.PI);

        GlStateManager.translate(
            handSide * (swingTranslateX + 0.64000005F),
            swingTranslateY - 0.6F + equippedProgress * -0.6F,
            swingTranslateZ - 0.71999997F);
        GlStateManager.rotate(handSide * 45.0F, 0.0F, 1.0F, 0.0F);

        float swingRotateZ = MathHelpers.sin(swingProgress * swingProgress * (float) Math.PI);
        float swingRotateY = MathHelpers.sin(swingSqrt * (float) Math.PI);

        GlStateManager.rotate(handSide * swingRotateY * 70.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(handSide * swingRotateZ * -20.0F, 0.0F, 0.0F, 1.0F);

        AbstractClientPlayer clientPlayer = mc.thePlayer;
        mc.getTextureManager()
            .bindTexture(clientPlayer.getLocationSkin());

        GlStateManager.translate(handSide * -1.0F, 3.6F, 3.5F);
        GlStateManager.rotate(handSide * 120.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(200.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(handSide * -135.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(handSide * 5.6F, 0.0F, 0.0F);

        RenderPlayer renderPlayer = (RenderPlayer) RenderManager.instance.getEntityRenderObject(clientPlayer);
        GlStateManager.disableCull();

        renderPlayer.renderFirstPersonArm(clientPlayer);

        GlStateManager.enableCull();
    }

    public static void transformSideFirstPerson(float equippedProgress) {
        GlStateManager.translate(1 * 0.56F, -0.52F + equippedProgress * -0.6F, -0.72F);
    }

    public static void transformEatFirstPerson(Minecraft mc, float partialTicks, ItemStack stack) {
        float itemUseTime = (float) mc.thePlayer.getItemInUseCount() - partialTicks + 1.0F;
        float itemUseProgress = itemUseTime / (float) stack.getMaxItemUseDuration();

        if (itemUseProgress < 0.8F) {
            float eatingBob = MathHelpers.abs(MathHelpers.cos(itemUseTime / 4.0F * (float) Math.PI) * 0.1F);
            GlStateManager.translate(0.0F, eatingBob, 0.0F);
        }

        float eatingProgress = 1.0F - (float) Math.pow((double) itemUseProgress, 27.0D);
        GlStateManager.translate(eatingProgress * 0.6F, eatingProgress * -0.5F, 0.0F);
        GlStateManager.rotate(eatingProgress * 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(eatingProgress * 10.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(eatingProgress * 30.0F, 0.0F, 0.0F, 1.0F);
    }

    public static void transformFirstPerson(float swingProgress) {
        float swingRotateY = MathHelpers.sin(swingProgress * swingProgress * (float) Math.PI);
        GlStateManager.rotate(45.0F + swingRotateY * -20.0F, 0.0F, 1.0F, 0.0F);

        float swingRotate = MathHelpers.sin(MathHelpers.sqrt(swingProgress) * (float) Math.PI);
        GlStateManager.rotate(swingRotate * -20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(swingRotate * -80.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(-45.0F, 0.0F, 1.0F, 0.0F);
    }
}
