package ruiseki.okcore.mixins.early.blockstate;

import net.minecraft.block.Block;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;

@Mixin(Block.class)
public abstract class MixinBlock implements IBlockStateNative {

    @Unique
    @Nullable
    private BlockStateContainer okcore$stateContainer;

    @Unique
    @Nullable
    private IBlockState okcore$defaultState;

    @Override
    public BlockStateContainer okcore$getStateContainer() {
        if (this.okcore$stateContainer == null) {
            Block block = (Block) (Object) this;

            BlockStateContainer.Builder builder = new BlockStateContainer.Builder(block);

            ((IBlockStateNative) this).okcore$createBlockStateDefinition(builder);

            this.okcore$stateContainer = builder.build();
        }

        return this.okcore$stateContainer;
    }

    @Override
    public void okcore$registerDefaultState(IBlockState state) {
        this.okcore$defaultState = state;
    }

    @Override
    public IBlockState okcore$getDefaultState() {
        if (this.okcore$defaultState == null) {
            this.okcore$defaultState = this.okcore$getStateContainer()
                .getBaseState();
        }
        return this.okcore$defaultState;
    }
}
