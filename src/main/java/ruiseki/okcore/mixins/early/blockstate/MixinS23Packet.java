package ruiseki.okcore.mixins.early.blockstate;

import net.minecraft.network.play.server.S23PacketBlockChange;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import ruiseki.okcore.block.state.IBlockStateS23;

@Mixin(S23PacketBlockChange.class)
public class MixinS23Packet implements IBlockStateS23 {

    @Unique
    @Nullable
    private int[] okcore$stateValues = null;

    @Override
    public void okcore$setState(@Nullable int[] stateValues) {
        this.okcore$stateValues = stateValues;
    }

    @Override
    @Nullable
    public int[] okcore$getState() {
        return this.okcore$stateValues;
    }
}
