package ruiseki.okcore.mixins.early.event.itemrender;

import java.util.Random;

import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ruiseki.okcore.event.gui.ItemRenderEvent;

@Mixin(value = ForgeHooksClient.class, remap = false)
public class MixinForgeHooksClient {

    @SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
    @Inject(method = "renderInventoryItem", cancellable = true, at = @At("HEAD"))
    private static void okcore$inventoryRenderEvent(RenderBlocks renderBlocks, TextureManager engine, ItemStack item,
        boolean inColor, float zLevel, float x, float y, CallbackInfoReturnable<Boolean> cir) {

        ItemRenderEvent.Inventory event = new ItemRenderEvent.Inventory(
            item,
            renderBlocks,
            engine,
            inColor,
            zLevel,
            x,
            y);

        if (MinecraftForge.EVENT_BUS.post(event)) {
            cir.setReturnValue(true);
        }
    }

    @SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
    @Inject(method = "renderEntityItem", cancellable = true, at = @At("HEAD"))
    private static void okcore$entityRenderEvent(EntityItem entity, ItemStack item, float bobing, float rotation,
        Random random, TextureManager engine, RenderBlocks renderBlocks, int count,
        CallbackInfoReturnable<Boolean> cir) {

        ItemRenderEvent.Entity event = new ItemRenderEvent.Entity(
            entity,
            item,
            renderBlocks,
            engine,
            bobing,
            rotation,
            random,
            count);

        if (MinecraftForge.EVENT_BUS.post(event)) {
            cir.setReturnValue(true);
        }
    }

    @SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
    @Inject(method = "renderEquippedItem", cancellable = true, at = @At("HEAD"))
    private static void okcore$equippedRenderEvent(IItemRenderer.ItemRenderType type, IItemRenderer customRenderer,
        RenderBlocks renderBlocks, EntityLivingBase entity, ItemStack item, CallbackInfo ci) {

        if (type == IItemRenderer.ItemRenderType.EQUIPPED) {
            ItemRenderEvent.Equipped event = new ItemRenderEvent.Equipped(item, entity, renderBlocks);

            if (MinecraftForge.EVENT_BUS.post(event)) {
                ci.cancel();
            }
        }

        if (type == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON) {
            ItemRenderEvent.EquippedFirstPerson event = new ItemRenderEvent.EquippedFirstPerson(
                item,
                entity,
                renderBlocks);

            if (MinecraftForge.EVENT_BUS.post(event)) {
                ci.cancel();
            }
        }
    }
}
