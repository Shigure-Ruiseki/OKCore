package ruiseki.okcore.mixins.early.capabilities;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ruiseki.okcore.capabilities.Capability;
import ruiseki.okcore.capabilities.CapabilityDispatcher;
import ruiseki.okcore.capabilities.ICapabilityInternal;
import ruiseki.okcore.capabilities.ICapabilityProvider;
import ruiseki.okcore.datastructure.LazyOptional;
import ruiseki.okcore.event.OKEventFactory;

@SuppressWarnings({ "UnusedMethod", "UnusedVariable" })
@Mixin(Chunk.class)
public abstract class MixinChunk implements ICapabilityProvider, ICapabilityInternal {

    @Unique
    @Nullable
    private CapabilityDispatcher okcore$capabilities;

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Inject(method = "<init>(Lnet/minecraft/world/World;II)V", at = @At("RETURN"))
    private void okcore$initCaps(World world, int x, int z, CallbackInfo ci) {
        this.okcore$capabilities = OKEventFactory.gatherCapabilities((Class) Chunk.class, (ICapabilityProvider) this);
    }

    @Override
    public <T> @NotNull LazyOptional<T> okcore$getCapability(@NotNull Capability<T> capability,
        @Nullable ForgeDirection facing) {
        return this.okcore$capabilities == null ? LazyOptional.empty()
            : this.okcore$capabilities.okcore$getCapability(capability, facing);
    }

    @Inject(method = "onChunkUnload()V", at = @At("HEAD"), remap = false)
    private void okcore$invalidateCaps(CallbackInfo ci) {
        if (this.okcore$capabilities != null) {
            this.okcore$capabilities.invalidate();
        }
    }

    @Nullable
    public CapabilityDispatcher okcoreinternal$getCapabilities() {
        return this.okcore$capabilities;
    }

    @Override
    public CapabilityDispatcher okcore$getCapabilities() {
        return this.okcore$capabilities;
    }
}
