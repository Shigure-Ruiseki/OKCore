package ruiseki.okcore.event.gui;

import java.util.Random;

import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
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

    public static class Equipped extends ItemRenderEvent {

        private final RenderBlocks renderBlocks;
        private final EntityLivingBase entity;

        public Equipped(ItemStack stack, RenderBlocks renderBlocks, EntityLivingBase entity) {
            super(ItemRenderType.EQUIPPED, stack);
            this.renderBlocks = renderBlocks;
            this.entity = entity;
        }

        public RenderBlocks getRenderBlocks() {
            return renderBlocks;
        }

        public EntityLivingBase getEntity() {
            return entity;
        }
    }

    public static class EquippedFirstPerson extends ItemRenderEvent {

        private final RenderBlocks renderBlocks;
        private final EntityLivingBase entity;

        public EquippedFirstPerson(ItemStack stack, RenderBlocks renderBlocks, EntityLivingBase entity) {
            super(ItemRenderType.EQUIPPED_FIRST_PERSON, stack);
            this.renderBlocks = renderBlocks;
            this.entity = entity;
        }

        public RenderBlocks getRenderBlocks() {
            return renderBlocks;
        }

        public EntityLivingBase getEntity() {
            return entity;
        }
    }
}
