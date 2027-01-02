package ruiseki.okcore.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.datastructure.BlockPos;

/**
 * Internal hooks for block interactions that operate on OKCore's native
 * blockstate representation.
 *
 * <p>
 * Vanilla activation entry points are final bridges in the OKCore base
 * block classes; implementations customize the state-oriented overload.
 * </p>
 */
public interface IBlockBehaviors extends IBlockStateNative {

    /**
     * Handles a block activation.
     *
     * @param state  native blockstate at the activated position
     * @param world  world containing the block
     * @param pos    activated block position
     * @param player player performing the activation
     * @param side   side that was clicked
     * @param hitX   local hit X coordinate
     * @param hitY   local hit Y coordinate
     * @param hitZ   local hit Z coordinate
     * @return true when the activation was handled
     */
    default boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        return false;
    }
}
