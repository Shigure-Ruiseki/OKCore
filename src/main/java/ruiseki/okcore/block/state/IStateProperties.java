package ruiseki.okcore.block.state;

import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.datastructure.BlockPos;

public interface IStateProperties {

    default boolean isSideSolid(IBlockAccess world, BlockPos pos, ForgeDirection side) {
        return this.asState()
            .getBlock()
            .isSideSolid(world, pos.getX(), pos.getY(), pos.getZ(), side);
    }

    private IBlockState asState() {
        return (IBlockState) this;
    }
}
