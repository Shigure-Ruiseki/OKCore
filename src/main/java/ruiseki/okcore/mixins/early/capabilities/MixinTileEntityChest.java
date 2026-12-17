package ruiseki.okcore.mixins.early.capabilities;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.capabilities.Capability;
import ruiseki.okcore.capabilities.CapabilityCache;
import ruiseki.okcore.datastructure.LazyOptional;
import ruiseki.okcore.item.capability.wrapper.ChestHandlerResolver;

@NotNullByDefault
@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(TileEntityChest.class)
public abstract class MixinTileEntityChest extends MixinTileEntity {

    @Unique
    private final CapabilityCache okcore$cache = new CapabilityCache();

    @Inject(method = "<init>*", at = @At("RETURN"))
    private void okcore$init(CallbackInfo ci) {
        TileEntityChest self = (TileEntityChest) (Object) this;
        okcore$cache.addCapabilityResolver(new ChestHandlerResolver(self));
    }

    @Override
    public <T> LazyOptional<T> okcore$getCapability(Capability<T> capability, @Nullable ForgeDirection facing) {
        LazyOptional<T> result = okcore$cache.getCapability(capability, facing);
        if (result.isPresent()) {
            return result;
        }
        return super.okcore$getCapability(capability, facing);
    }

    @Inject(method = "invalidate", at = @At("RETURN"))
    private void okcore$invalidate(CallbackInfo ci) {
        okcore$cache.invalidateAll();
    }

    @Override
    public NBTTagCompound serializeNBT() {
        return super.serializeNBT();
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        super.deserializeNBT(tag);
    }
}
