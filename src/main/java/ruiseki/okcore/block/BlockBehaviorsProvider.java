package ruiseki.okcore.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.ApiStatus;

import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;

public class BlockBehaviorsProvider {

    private final IBlockBehaviors behaviors;

    public BlockBehaviorsProvider(IBlockBehaviors behaviors) {
        this.behaviors = behaviors;
    }

    @Deprecated
    @ApiStatus.OverrideOnly
    @ApiStatus.NonExtendable
    public void onNeighborBlockChange(World worldIn, int x, int y, int z, Block neighbor) {
        BlockPos pos = new BlockPos(x, y, z);
        this.behaviors.neighborChanged(BlockStateHelpers.getBlockState(worldIn, pos), worldIn, pos, neighbor);
    }

    @Deprecated
    @ApiStatus.OverrideOnly
    @ApiStatus.NonExtendable
    public boolean onBlockActivated(World worldIn, int x, int y, int z, EntityPlayer player, int side, float subX,
        float subY, float subZ) {
        BlockPos pos = new BlockPos(x, y, z);
        return this.behaviors.onBlockActivated(
            worldIn,
            pos,
            BlockStateHelpers.getBlockState(worldIn, pos),
            player,
            ForgeDirection.getOrientation(side),
            subX,
            subY,
            subZ);
    }

    @Deprecated
    @ApiStatus.OverrideOnly
    @ApiStatus.NonExtendable
    public int quantityDropped(int meta, int fortune, Random random) {
        return this.behaviors.quantityDropped(this.behaviors.okcore$getStateFromMeta(meta), fortune, random);
    }
}
