package ruiseki.okcore.mixins.early.blockstate;

import net.minecraft.block.Block;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;

@Mixin(Block.class)
@Implements({ @Interface(iface = IBlockStateNative.class, prefix = "okcorestate$") })
public abstract class MixinBlock {

    @Unique
    @Nullable
    private BlockStateContainer okcore$stateContainer;

    @Unique
    @Nullable
    private IBlockState okcore$defaultState;

    public BlockStateContainer okcorestate$getStateContainer() {
        if (this.okcore$stateContainer == null) {
            Block block = (Block) (Object) this;

            BlockStateContainer.Builder builder = new BlockStateContainer.Builder(block);

            ((IBlockStateNative) this).createBlockStateDefinition(builder);

            this.okcore$stateContainer = builder.build();
        }

        return this.okcore$stateContainer;
    }

    public void okcorestate$registerDefaultState(IBlockState state) {
        this.okcore$defaultState = state;
    }

    public IBlockState okcorestate$getDefaultState() {
        if (this.okcore$defaultState == null) {
            this.okcore$defaultState = this.okcorestate$getStateContainer()
                .getBaseState();
        }
        return this.okcore$defaultState;
    }
}
