package ruiseki.okcore.block;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;

import ruiseki.okcore.datastructure.BlockPos;

/** Supplies the GTNHLib block state to use when an ItemBlock places this block. */
public interface IBlockStatePlacement {

    /**
     * Creates the state for a placement operation. Override to apply block-specific saved or metadata properties.
     */
    default BlockState getStateForPlacement(World world, BlockPos pos, ForgeDirection facing, float hitX, float hitY,
        float hitZ, int metadata, EntityLivingBase placer) {
        return BlockStates.getState((Block) this, metadata);
    }
}
