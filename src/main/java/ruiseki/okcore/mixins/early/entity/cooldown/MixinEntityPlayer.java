package ruiseki.okcore.mixins.early.entity.cooldown;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.entity.cooldown.ICooldownHandler;
import ruiseki.okcore.entity.cooldown.ItemCooldowns;
import ruiseki.okcore.entity.cooldown.ItemCooldownsServer;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer implements ICooldownHandler {

    @Unique
    private ItemCooldowns okcore$itemCooldowm = this.okcore$createItemCooldowns();

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void okcore$onPlayerUpdate(CallbackInfo ci) {
        if (this.okcore$itemCooldowm != null) {
            this.okcore$itemCooldowm.tick();
        }
    }

    @Unique
    private ItemCooldowns okcore$createItemCooldowns() {
        if ((Object) this instanceof EntityPlayerMP) {
            this.okcore$itemCooldowm = new ItemCooldownsServer((EntityPlayerMP) (Object) this);
        } else {
            this.okcore$itemCooldowm = new ItemCooldowns();
        }
        return this.okcore$itemCooldowm;
    }

    @Override
    public ItemCooldowns okcore$getItemCooldowns() {
        return this.okcore$itemCooldowm;
    }
}
