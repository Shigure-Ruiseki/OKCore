package ruiseki.okcore.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.tileentity.TileEntityOK;

/**
 * Block with a tile entity and a custom GUI framework.
 */
public abstract class BlockTileGui extends BlockTile implements IBlockPropertyProvider, IBlockGui {

    public BlockTileGui(Material material, Class<? extends TileEntityOK> tileEntity) {
        super(material, tileEntity);
    }

    @Override
    public boolean isNormalCube() {
        return false;
    }

    @Override
    public boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player,
        ForgeDirection side, float subX, float subY, float subZ) {
        if (super.onBlockActivated(state, world, pos, player, side, subX, subY, subZ)) {
            return true;
        }

        Vec3 hitVec = Vec3.createVectorHelper(pos.getX() + subX, pos.getY() + subY, pos.getZ() + subZ);
        MovingObjectPosition rayTraceResult = new MovingObjectPosition(
            pos.getX(), pos.getY(), pos.getZ(), side.ordinal(), hitVec);

        return IBlockGui.onBlockActivatedHook(
            this,
            this::getGuiProvider,
            state,
            world,
            pos,
            player,
            rayTraceResult);
    }
}
