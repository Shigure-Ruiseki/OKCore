package ruiseki.okcore.mixins.early.modcompat.backhand;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.modcompat.backhand.event.RenderOffhandItemEvent;
import xonin.backhand.client.utils.BackhandRenderHelper;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(BackhandRenderHelper.class)
public abstract class MixinBackhandRenderHelper {

    @Inject(
        method = "renderOffhandItemIn3rdPerson(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/client/model/ModelBiped;F)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private static void okcore$onRenderOffhandItemPre(EntityPlayer player, ModelBiped model, float partialTicks,
        CallbackInfo ci) {
        RenderOffhandItemEvent.Pre event = new RenderOffhandItemEvent.Pre(player, model, partialTicks);

        if (MinecraftForge.EVENT_BUS.post(event)) {
            ci.cancel();
        }
    }

    @Inject(
        method = "renderOffhandItemIn3rdPerson(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/client/model/ModelBiped;F)V",
        at = @At("RETURN"),
        remap = false)
    private static void okcore$onRenderOffhandItemPost(EntityPlayer player, ModelBiped model, float partialTicks,
        CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new RenderOffhandItemEvent.Post(player, model, partialTicks));
    }
}
