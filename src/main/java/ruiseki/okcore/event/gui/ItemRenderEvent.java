package ruiseki.okcore.event.gui;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.tileentity.RenderItemFrame;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

@Cancelable
public abstract class ItemRenderEvent extends Event {

    private final ItemRenderType type;
    private final ItemStack stack;

    public ItemRenderEvent(ItemRenderType type, ItemStack stack) {
        this.type = type;
        this.stack = stack;
    }

    public ItemRenderType getType() {
        return type;
    }

    public ItemStack getStack() {
        return stack;
    }

    public static class Inventory extends ItemRenderEvent {

        private final RenderBlocks renderBlocks;
        private final TextureManager engine;
        private final boolean inColor;
        private final float zLevel;
        private final float x;
        private final float y;

        public Inventory(ItemStack stack, RenderBlocks renderBlocks, TextureManager engine, boolean inColor,
            float zLevel, float x, float y) {
            super(ItemRenderType.INVENTORY, stack);
            this.renderBlocks = renderBlocks;
            this.engine = engine;
            this.inColor = inColor;
            this.zLevel = zLevel;
            this.x = x;
            this.y = y;
        }

        public RenderBlocks getRenderBlocks() {
            return renderBlocks;
        }

        public TextureManager getEngine() {
            return engine;
        }

        public boolean isInColor() {
            return inColor;
        }

        public float getZLevel() {
            return zLevel;
        }

        public float getX() {
            return x;
        }

        public float getY() {
            return y;
        }
    }

    public static class Entity extends ItemRenderEvent {

        private final EntityItem entity;
        private final RenderBlocks renderBlocks;
        private final TextureManager engine;
        private final float bobing;
        private final float rotation;
        private final Random random;
        private final int count;

        public Entity(EntityItem entity, ItemStack stack, RenderBlocks renderBlocks, TextureManager engine,
            float bobing, float rotation, Random random, int count) {
            super(ItemRenderType.ENTITY, stack);
            this.entity = entity;
            this.renderBlocks = renderBlocks;
            this.engine = engine;
            this.bobing = bobing;
            this.rotation = rotation;
            this.random = random;
            this.count = count;
        }

        public EntityItem getEntity() {
            return entity;
        }

        public RenderBlocks getRenderBlocks() {
            return renderBlocks;
        }

        public TextureManager getEngine() {
            return engine;
        }

        public float getBobing() {
            return bobing;
        }

        public float getRotation() {
            return rotation;
        }

        public Random getRandom() {
            return random;
        }

        public int getCount() {
            return count;
        }
    }

    public static class ItemFrame extends ItemRenderEvent {

        private final EntityItemFrame itemFrame;
        private final RenderItemFrame renderFrame;

        public ItemFrame(ItemStack stack, EntityItemFrame itemFrame, RenderItemFrame renderFrame) {
            super(ItemRenderType.EQUIPPED, stack);
            this.itemFrame = itemFrame;
            this.renderFrame = renderFrame;
        }

        public EntityItemFrame getItemFrame() {
            return itemFrame;
        }

        public RenderItemFrame getRenderItemFrame() {
            return renderFrame;
        }
    }

    public static class Equipped extends Render {

        public Equipped(ItemStack stack, EntityLivingBase entity, RenderBlocks renderBlocks) {
            super(ItemRenderType.EQUIPPED, stack, entity, renderBlocks);
        }
    }

    public static class EquippedFirstPerson extends Render {

        public EquippedFirstPerson(ItemStack stack, EntityLivingBase entity, RenderBlocks renderBlocks) {
            super(ItemRenderType.EQUIPPED_FIRST_PERSON, stack, entity, renderBlocks);
        }
    }

    public static class Render extends ItemRenderEvent {

        private final RenderBlocks renderBlocks;
        private final EntityLivingBase entity;

        public Render(ItemRenderType type, ItemStack stack, EntityLivingBase entity, RenderBlocks renderBlocks) {
            super(type, stack);
            this.renderBlocks = renderBlocks;
            this.entity = entity;
        }

        public EntityLivingBase getEntity() {
            return entity;
        }

        public RenderBlocks getRenderBlocks() {
            return renderBlocks;
        }
    }

    public static class RenderFirstPerson extends ItemRenderEvent {

        private final Minecraft mc;
        private final float partialTicks;
        private final float prevEquippedProgress;
        private final float equippedProgress;

        public RenderFirstPerson(ItemStack stack, Minecraft mc, float partialTicks, float prevEquippedProgress,
            float equippedProgress) {
            super(ItemRenderType.EQUIPPED_FIRST_PERSON, stack);
            this.mc = mc;
            this.partialTicks = partialTicks;
            this.prevEquippedProgress = prevEquippedProgress;
            this.equippedProgress = equippedProgress;
        }

        public Minecraft getMinecraft() {
            return mc;
        }

        public float getPartialTicks() {
            return partialTicks;
        }

        public float getPrevEquippedProgress() {
            return prevEquippedProgress;
        }

        public float getEquippedProgress() {
            return equippedProgress;
        }
    }
}
