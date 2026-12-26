package ruiseki.okcore.mixins.early.event.itemrender;

import net.minecraft.client.renderer.tileentity.RenderItemFrame;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraftforge.common.MinecraftForge;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.event.gui.ItemRenderEvent;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(RenderItemFrame.class)
public abstract class MixinRenderItemFrame {

    @Inject(
        method = "func_82402_b(Lnet/minecraft/entity/item/EntityItemFrame;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/item/EntityItemFrame;getDisplayedItem()Lnet/minecraft/item/ItemStack;",
            shift = At.Shift.AFTER),
        cancellable = true)
    private void okcore$onRenderItemFrame(EntityItemFrame frame, CallbackInfo ci) {
        ItemRenderEvent.ItemFrame event = new ItemRenderEvent.ItemFrame(
            frame.getDisplayedItem(),
            frame,
            (RenderItemFrame) (Object) this);
        if (MinecraftForge.EVENT_BUS.post(event)) {
            ci.cancel();
        }
    }
}
