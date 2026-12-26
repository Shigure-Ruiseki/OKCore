package ruiseki.okcore.core.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.block.BlockDoorBase;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.datastructure.BlockPos;

public class BlockDoorTest extends BlockDoorBase {

    public BlockDoorTest(Material material) {
        super(material);
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        return super.onBlockActivated(worldIn, pos, state, playerIn, side, hitX, hitY, hitZ);
    }
}
