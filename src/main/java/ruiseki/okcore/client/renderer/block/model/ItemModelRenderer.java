package ruiseki.okcore.client.renderer.block.model;

import static com.gtnewhorizon.gtnhlib.client.model.ModelISBRH.diffuseLight;
import static com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing.VALUES;
import static net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED;
import static net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON;
import static net.minecraftforge.client.IItemRenderer.ItemRenderType.INVENTORY;
import static net.minecraftforge.client.IItemRenderer.ItemRendererHelper.INVENTORY_BLOCK;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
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

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ruiseki.okcore.client.renderer.block.model.color.ItemColors;
import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.client.renderer.item.ItemRendererBase;
import ruiseki.okcore.enums.EnumHand;
import ruiseki.okcore.event.gui.ItemRenderEvent;
import ruiseki.okcore.helper.ItemHelpers;
import ruiseki.okcore.helper.ModelHelpers;
import ruiseki.okcore.helper.RenderHelpers;

public class ItemModelRenderer extends ItemRendererBase {

    public static final ItemModelRenderer INSTANCE = new ItemModelRenderer();

    private final ItemModelContext itemContext = new ItemModelContext();

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        boolean isBlock = Block.getBlockFromItem(item.getItem()) != Blocks.air;

        if (type == ItemRenderType.INVENTORY) {
            return isBlock && helper == ItemRendererHelper.INVENTORY_BLOCK;
        }

        if (type == ItemRenderType.ENTITY) {
            return helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING
                || (isBlock && helper == ItemRendererHelper.BLOCK_3D);
        }

        if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return isBlock && helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }

        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, EnumHand hand, Object... data) {
        boolean matrixPushed = false;
        boolean drawing = false;

        try {
            createContext(itemContext, type, stack, hand, data);

            BakedModel model = ModelRegistry.getStackModel(this.itemContext);
            final Tessellator tessellator = TessellatorManager.get();
            RenderHelpers.bindTexture(TextureMap.locationBlocksTexture);

            GL11.glPushMatrix();
            matrixPushed = true;

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);

            // Apply ItemBlock BlockBench Display
            applyItemDisplay(itemContext, model, type);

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

                    final float shade = type == INVENTORY && !shouldUseRenderHelper(INVENTORY, stack, INVENTORY_BLOCK)
                        ? 1.0f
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

    public void createContext(ItemModelContext context, ItemRenderType type, ItemStack item, EnumHand hand,
        Object... data) {
        World world = null;
        EntityLivingBase entity = null;

        switch (type) {
            case ENTITY -> {
                // data[0] = RenderBlocks
                // data[1] = EntityItem (extends Entity, not EntityLivingBase)
                Entity renderEntity = (Entity) data[1];
                world = renderEntity.worldObj;
            }
            case EQUIPPED, EQUIPPED_FIRST_PERSON -> {
                // data[0] = RenderBlocks
                // data[1] = EntityLivingBase
                entity = (EntityLivingBase) data[1];
                world = entity.worldObj;
            }
            case FIRST_PERSON_MAP -> {
                // data[0] = EntityPlayer
                // data[1] = TextureManager
                // data[2] = MapData
                entity = (EntityLivingBase) data[0];
                world = entity.worldObj;
            }
            case INVENTORY -> {
                // data[0] = RenderBlocks
            }
            default -> {}
        }

        context.set(item, world, entity, type, hand);
    }

    public static void applyItemDisplay(ItemModelContext context, BakedModel model, ItemRenderType type) {
        boolean leftHand = context.getHand() == EnumHand.OFF_HAND;
        ModelDeserializer.Position pos = switch (type) {
            case EQUIPPED -> leftHand ? ModelDeserializer.Position.THIRDPERSON_LEFTHAND
                : ModelDeserializer.Position.THIRDPERSON_RIGHTHAND;
            case EQUIPPED_FIRST_PERSON -> leftHand ? ModelDeserializer.Position.FIRSTPERSON_LEFTHAND
                : ModelDeserializer.Position.FIRSTPERSON_RIGHTHAND;
            case ENTITY -> ModelDeserializer.Position.GROUND;
            case INVENTORY -> ModelDeserializer.Position.GUI;
            default -> ModelDeserializer.Position.GROUND;
        };

        ModelDeserializer.Position.ModelDisplay display = model.getDisplay(pos, context);

        Vector3f r = display.rotation();
        Vector3f t = display.translation();
        Vector3f s = display.scale();
        float pivot = 0.5f;

        // BlockBench to Position
        GL11.glTranslatef(t.x / 16f, t.y / 16f, t.z / 16f);

        GL11.glTranslatef(pivot, pivot, pivot);
        if (leftHand && (type == EQUIPPED_FIRST_PERSON || type == EQUIPPED)) {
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
        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(event.getStack(), event.getType());
        if (!(renderer instanceof ItemModelRenderer)) return;
        ModelHelpers.renderInventory(
            renderer,
            event.getStack(),
            event.getX(),
            event.getY(),
            event.getZLevel(),
            event.isInColor(),
            event.getRenderBlocks());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityRender(ItemRenderEvent.Entity event) {
        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(event.getStack(), event.getType());
        if (!(renderer instanceof ItemModelRenderer)) return;
        ModelHelpers.renderEntity(
            renderer,
            event.getStack(),
            event.getEntity(),
            event.getBobing(),
            event.getRotation(),
            event.getRandom(),
            event.getRenderBlocks(),
            event.getCount());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEquippedFirstPersonRender(ItemRenderEvent.EquippedFirstPerson event) {
        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(event.getStack(), event.getType());
        if (!(renderer instanceof ItemModelRenderer)) return;
        ModelHelpers
            .renderItem(renderer, event.getType(), event.getStack(), event.getRenderBlocks(), event.getEntity());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEquippedRender(ItemRenderEvent.Equipped event) {
        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(event.getStack(), event.getType());
        if (!(renderer instanceof ItemModelRenderer)) return;
        ModelHelpers
            .renderItem(renderer, event.getType(), event.getStack(), event.getRenderBlocks(), event.getEntity());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRenderFirstPerson(ItemRenderEvent.RenderFirstPerson event) {
        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(event.getStack(), event.getType());
        if (!(renderer instanceof ItemModelRenderer)) return;
        RenderHelpers.renderModelInFirstPerson(
            event.getStack(),
            event.getPartialTicks(),
            event.getMinecraft(),
            event.getPrevEquippedProgress(),
            event.getEquippedProgress());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onRenderPlayerSpecials(RenderPlayerEvent.Specials.Pre event) {
        ItemStack mainHand = event.entityPlayer.getEquipmentInSlot(0);
        if (ItemHelpers.isEmpty(mainHand)) return;

        IItemRenderer renderer = MinecraftForgeClient.getItemRenderer(mainHand, ItemRenderType.EQUIPPED);
        if (!(renderer instanceof ItemModelRenderer)) return;

        event.renderItem = false;
    }
}
