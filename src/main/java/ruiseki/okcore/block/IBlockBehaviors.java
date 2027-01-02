package ruiseki.okcore.block;

import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.datastructure.BlockPos;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Internal hooks for block interactions that operate on OKCore's native
 * blockstate representation.
 *
 * <p>The vanilla activation entry point is bridged by OKCore block base
 * classes, so implementations do not need a Mixin.</p>
 */
public interface IBlockBehaviors extends IBlockStateNative {

    /**
     * Handles a block activation.
     *
     * @param state the native state at the activated position
     * @param pos the activated block position
     * @param side the side that was clicked
     * @return true when the activation was handled
     */
    boolean onBlockActivated(IBlockState state, BlockPos pos, ForgeDirection side);
}
