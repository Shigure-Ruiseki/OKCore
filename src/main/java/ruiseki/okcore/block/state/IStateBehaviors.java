package ruiseki.okcore.block.state;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import ruiseki.okcore.block.IBlockBehaviors;
import ruiseki.okcore.datastructure.BlockPos;

public interface IStateBehaviors {

    default void neighborChanged(World worldIn, BlockPos pos, Block blockIn) {
        Block block = asState().getBlock();
        if (block instanceof IBlockBehaviors behaviors) {
            behaviors.neighborChanged(this.asState(), worldIn, pos, blockIn);
        } else {
            block.onNeighborBlockChange(worldIn, pos.getX(), pos.getY(), pos.getZ(), blockIn);
        }
    }

    private IBlockState asState() {
        return (IBlockState) this;
    }
}
