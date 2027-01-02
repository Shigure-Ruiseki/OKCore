package ruiseki.okcore.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraft.world.World;

import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.datastructure.BlockPos;

/**
 * Block without a tile entity with a GUI that can hold ExtendedConfigs.
 * The container and GUI must be set inside the constructor of the extension.
 *
 * @author rubensworks
 *
 */
public abstract class BlockGui extends BlockBase implements IBlockPropertyProvider, IBlockGui {

    /**
     * Make a new block instance.
     *
     * @param material Material of this blockState.
     */
    public BlockGui(Material material) {
        super(material);
    }

    @Override
    public boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player,
        ForgeDirection side, float subX, float subY, float subZ) {
        if (super.onBlockActivated(state, world, pos, player, side, subX, subY, subZ)) {
            return true;
        }

        // Drop through if the player is sneaking
        if (player.isSneaking()) {
            return false;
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
