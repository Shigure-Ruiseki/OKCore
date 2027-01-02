package ruiseki.okcore.client.renderer.block.model;

import static com.gtnewhorizon.gtnhlib.client.model.ModelISBRH.diffuseLight;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.VALUES;
import static net.minecraftforge.client.IItemRenderer.ItemRendererHelper.INVENTORY_BLOCK;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.RenderPlayerEvent;

import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.client.model.ModelISBRH;
import com.gtnewhorizon.gtnhlib.client.model.baked.BakedModel;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelDeserializer;
import com.gtnewhorizon.gtnhlib.client.renderer.TessellatorManager;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadView;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ruiseki.okcore.client.renderer.block.model.color.ItemColors;
import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.entity.IRenderLivingBase;
import ruiseki.okcore.client.renderer.entity.layers.ILayerRenderer;
import ruiseki.okcore.client.renderer.entity.layers.LayerCustomHead;
import ruiseki.okcore.client.renderer.entity.layers.LayerHeldItem;
import ruiseki.okcore.client.renderer.item.IItemRendererExtended;
import ruiseki.okcore.client.renderer.item.ItemRenderContext;
import ruiseki.okcore.enums.DisplayPosition;
import ruiseki.okcore.event.gui.ItemRenderEvent;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.helper.ModelHelpers;
import ruiseki.okcore.helper.RenderHelpers;

public class ItemModelRenderer implements IItemRendererExtended {

    public static final ItemModelRenderer INSTANCE = new ItemModelRenderer();

    private final ItemModelContext itemContext = new ItemModelContext();

    @Override
    public boolean handleRenderType(ItemStack item, DisplayPosition type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(DisplayPosition position, ItemStack item, ItemRendererHelper helper) {
        boolean isBlock = Block.getBlockFromItem(item.getItem()) != Blocks.air;

        if (position == DisplayPosition.GUI) {
            return isBlock && helper == INVENTORY_BLOCK;
        }

        if (position == DisplayPosition.GROUND) {
            return helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING
                || (isBlock && helper == ItemRendererHelper.BLOCK_3D);
        }

        if (position == DisplayPosition.THIRD_PERSON_LEFT_HAND || position == DisplayPosition.THIRD_PERSON_RIGHT_HAND
            || position == DisplayPosition.FIRST_PERSON_LEFT_HAND
            || position == DisplayPosition.FIRST_PERSON_RIGHT_HAND) {
            return isBlock && helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }

        return false;
    }

    @Override
    public void renderItem(DisplayPosition position, ItemStack stack, Object... data) {
        boolean matrixPushed = false;
        boolean drawing = false;

        try {
            createContext(itemContext, position, stack, data);

            BakedModel model = ItemModelRegistry.getStackModel(this.itemContext);
            final Tessellator tessellator = TessellatorManager.get();
            RenderHelpers.bindTexture(TextureMap.locationBlocksTexture);

            GL11.glPushMatrix();
            matrixPushed = true;

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);

            // Apply ItemBlock BlockBench Display
            applyItemDisplay(itemContext, model, position);

            tessellator.startDrawingQuads();
            drawing = true;

            int color = -1;
            for (ModelQuadFacing dir : VALUES) {
                // I don't *like* reseeding the RNG before each quad get, but it seems like the only way to ensure a
                itemContext.quadFacing = dir;

                final var quads = model.getQuads(itemContext);
                if (quads.isEmpty()) continue;

                for (ModelQuadView quad : quads) {
                    int quadColor = color;

                    // If true use tintIndex color
                    if (quad.getColorIndex() != -1) {
                        quadColor = ItemColors.colorMultiplier(stack, quad.getColorIndex());
                    }

                    final float r = (quadColor >> 16 & 255) / 255f;
                    final float g = (quadColor >> 8 & 255) / 255f;
                    final float b = (quadColor & 255) / 255f;

                    final float shade = position == DisplayPosition.GUI
                        && !shouldUseRenderHelper(DisplayPosition.GUI, stack, INVENTORY_BLOCK) ? 1.0f
                            : diffuseLight(quad.getComputedFaceNormal());
                    tessellator.setColorOpaque_F(r * shade, g * shade, b * shade);
                    ModelISBRH.INSTANCE.get()
                        .renderQuad(quad, 0f, 0f, 0f, tessellator, null);
                }
            }

            tessellator.draw();
            drawing = false;
        } finally {
            try {
                if (drawing) {
                    TessellatorManager.get()
                        .draw();
                }
            } finally {
                GL11.glEnable(GL11.GL_LIGHTING);
                GL11.glDisable(GL11.GL_BLEND);

                if (matrixPushed) {
                    GL11.glPopMatrix();
                }

                itemContext.reset();
            }
        }
    }

    public void createContext(ItemModelContext context, DisplayPosition position, ItemStack item, Object... data) {
        World world = null;
        EntityLivingBase entity = null;

        switch (position) {
            case GROUND -> {
                // data[0] = RenderBlocks
                // data[1] = EntityItem (extends Entity, not EntityLivingBase)
                Entity renderEntity = (Entity) data[1];
                world = renderEntity.worldObj;
            }
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
                // data[0] = RenderBlocks
                // data[1] = EntityLivingBase
                entity = (EntityLivingBase) data[1];
                world = entity.worldObj;
            }
            case HEAD -> {
                // data[0] = EntityLivingBase
                entity = (EntityLivingBase) data[0];
                world = entity.worldObj;
            }
            case GUI -> {
                // data[0] = RenderBlocks
            }
            default -> {}
        }

        context.set(item, world, entity, position);
    }

    public static void applyItemDisplay(ItemModelContext context, BakedModel model, DisplayPosition position) {
        ModelDeserializer.Position pos = switch (position) {
            case GUI -> ModelDeserializer.Position.GUI;
            case FIRST_PERSON_LEFT_HAND -> ModelDeserializer.Position.FIRSTPERSON_LEFTHAND;
            case FIRST_PERSON_RIGHT_HAND -> ModelDeserializer.Position.FIRSTPERSON_RIGHTHAND;
            case THIRD_PERSON_LEFT_HAND -> ModelDeserializer.Position.THIRDPERSON_LEFTHAND;
            case THIRD_PERSON_RIGHT_HAND -> ModelDeserializer.Position.THIRDPERSON_RIGHTHAND;
            case HEAD -> ModelDeserializer.Position.HEAD;
            case GROUND -> ModelDeserializer.Position.GROUND;
            case FIXED -> ModelDeserializer.Position.FIXED;
            default -> null;
        };

        ModelDeserializer.Position.ModelDisplay display = model.getDisplay(pos, context);

        Vector3f r = display.rotation();
        Vector3f t = display.translation();
        Vector3f s = display.scale();
        float pivot = 0.5f;

        // BlockBench to Position
        GL11.glTranslatef(t.x / 16f, t.y / 16f, t.z / 16f);

        GL11.glTranslatef(pivot, pivot, pivot);
        if (position == DisplayPosition.THIRD_PERSON_LEFT_HAND || position == DisplayPosition.FIRST_PERSON_LEFT_HAND) {
            GL11.glRotatef(r.x, 1.0f, 0.0f, 0.0f);
            GL11.glRotatef(-r.y, 0.0f, 1.0f, 0.0f);
            GL11.glRotatef(-r.z, 0.0f, 0.0f, 1.0f);
        } else {
            GL11.glRotatef(r.x, 1.0f, 0.0f, 0.0f);
            GL11.glRotatef(r.y, 0.0f, 1.0f, 0.0f);
            GL11.glRotatef(r.z, 0.0f, 0.0f, 1.0f);
        }

        GL11.glScaled(s.x, s.y, s.z);
        GL11.glTranslatef(-pivot, -pivot, -pivot);
    }

    @SubscribeEvent
    public void onInventoryRender(ItemRenderEvent.Inventory event) {
        ItemStack stack = event.getStack();
        if (ItemHelpers.isEmpty(stack, false)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(stack, event.getType());
        if (!(renderer instanceof IItemRendererExtended extended)) return;
        ModelHelpers.renderInventory(
            extended,
            stack,
            event.getX(),
            event.getY(),
            event.getZLevel(),
            event.isInColor(),
            event.getRenderBlocks());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityRender(ItemRenderEvent.Entity event) {
        ItemStack stack = event.getStack();
        if (ItemHelpers.isEmpty(stack, false)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(stack, event.getType());
        if (!(renderer instanceof IItemRendererExtended extended)) return;
        ModelHelpers.renderEntity(
            extended,
            stack,
            event.getEntity(),
            event.getBobing(),
            event.getRotation(),
            event.getRandom(),
            event.getRenderBlocks(),
            event.getCount());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityItemFrameRender(ItemRenderEvent.ItemFrame event) {
        ItemStack stack = event.getStack();
        if (ItemHelpers.isEmpty(stack, false)) return;

        IItemRenderer renderer = RenderHelpers.getItemRenderer(stack, DisplayPosition.FIXED);
        if (!(renderer instanceof IItemRendererExtended extended)) return;
        ModelHelpers.renderEntityItemFrame(
            extended,
            DisplayPosition.FIXED,
            stack,
            event.getItemFrame(),
            event.getRenderItemFrame());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEquippedFirstPersonRender(ItemRenderEvent.EquippedFirstPerson event) {
        ItemStack stack = event.getStack();
        if (ItemHelpers.isEmpty(stack, false)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(stack, event.getType());
        if (!(renderer instanceof IItemRendererExtended extended)) return;
        ModelHelpers.renderItem(
            extended,
            ItemRenderContext.INSTANCE.getPosition(),
            stack,
            event.getRenderBlocks(),
            event.getEntity());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEquippedRender(ItemRenderEvent.Equipped event) {
        ItemStack stack = event.getStack();
        if (ItemHelpers.isEmpty(stack, false)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(stack, event.getType());
        if (!(renderer instanceof IItemRendererExtended extended)) return;
        ModelHelpers.renderItem(
            extended,
            ItemRenderContext.INSTANCE.getPosition(),
            stack,
            event.getRenderBlocks(),
            event.getEntity());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRenderFirstPerson(ItemRenderEvent.RenderFirstPerson event) {
        ItemStack stack = event.getStack();
        if (ItemHelpers.isEmpty(stack, false)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(stack, event.getType());
        if (!(renderer instanceof IItemRendererExtended)) return;
        RenderHelpers.renderModelInFirstPerson(
            stack,
            event.getPartialTicks(),
            event.getMinecraft(),
            event.getPrevEquippedProgress(),
            event.getEquippedProgress());
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onVanillaPlayerSpecials(RenderPlayerEvent.Specials.Pre event) {
        Render entityRenderer = RenderManager.instance.getEntityRenderObject(event.entityPlayer);
        if (!(entityRenderer instanceof IRenderLivingBase livingRenderer)) {
            return;
        }

        if (!event.renderItem) {
            livingRenderer.okcore$cancelLayers(LayerHeldItem.class);
        }
        if (!event.renderHelmet) {
            livingRenderer.okcore$cancelLayers(LayerCustomHead.class);
        }
    }

    @SubscribeEvent
    public void onVanillaEquippedItemRender(ItemRenderEvent.Render event) {
        if (event.getType() != ItemRenderType.EQUIPPED || ItemRenderContext.INSTANCE.isActive()) {
            return;
        }

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(event.getStack(), event.getType());
        if (!(renderer instanceof IItemRendererExtended) || !hasReplacementLayer(event.getEntity(), event.getStack())) {
            return;
        }

        event.setCanceled(true);
    }

    private static boolean hasReplacementLayer(EntityLivingBase entity, ItemStack stack) {
        if (entity == null || ItemHelpers.isEmpty(stack)) {
            return false;
        }

        Class<? extends ILayerRenderer<?>> expectedLayer;
        if (entity.getEquipmentInSlot(0) == stack) {
            expectedLayer = LayerHeldItem.class;
        } else if (entity.getEquipmentInSlot(4) == stack && !(ItemHelpers.getItem(stack) instanceof ItemArmor)) {
            expectedLayer = LayerCustomHead.class;
        } else {
            return false;
        }

        Render entityRenderer = RenderManager.instance.getEntityRenderObject(entity);
        if (!(entityRenderer instanceof IRenderLivingBase livingRenderer)) {
            return false;
        }

        for (ILayerRenderer<?> layer : livingRenderer.okcore$getLayerRenderers()) {
            if (expectedLayer.isInstance(layer) && livingRenderer.okcore$shouldRenderLayer(layer)) {
                return true;
            }
        }

        return false;
    }
}
