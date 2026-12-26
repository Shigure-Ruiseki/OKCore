package ruiseki.okcore.block.state;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.datastructure.BlockPos;

public interface IBlockStateNative {

    BlockStateContainer okcore$getStateContainer();

    default void okcore$createBlockStateDefinition(BlockStateContainer.Builder builder) {
        builder.add(BlockStateProperties.META);
    }

    void okcore$registerDefaultState(IBlockState state);

    IBlockState okcore$getDefaultState();

    default Block okcore$getBlockFromState(IBlockState state) {
        return (Block) this;
    }

    default int okcore$getMetaFromState(IBlockState state) {
        return state.getValue(BlockStateProperties.META);
    }

    default IBlockState okcore$getStateFromMeta(int meta) {
        return this.okcore$getDefaultState()
            .withProperty(BlockStateProperties.META, meta);
    }

    default boolean okcore$isSameBlock(Block newBlock) {
        return newBlock == this;
    }

    /// Creates the initial block state for this block from the supplied block
    /// instance and metadata.
    ///
    /// <p>This method is used when a block state needs to be initialized from
    /// external block data, such as when a block is placed, replaced, or restored
    /// from a network update.</p>
    ///
    /// <p>The default implementation starts with {@link #okcore$getDefaultState()} and
    /// initializes the {@link MetaProperty} with the supplied metadata.</p>
    ///
    /// <p>Override this method to initialize additional properties or customize
    /// the initial state based on the supplied block instance and metadata.</p>
    ///
    /// @param block the block instance associated with the initial state
    /// @param meta the metadata associated with the block
    /// @return the initialized block state
    default IBlockState okcore$getInitialState(Block block, int meta) {
        return this.okcore$getDefaultState()
            .withProperty(BlockStateProperties.META, meta);
    }

    /// Updates or migrates the block state when the block instance changes but
    /// both block instances represent the same logical block.
    ///
    /// This method is called when {@link #okcore$isSameBlock(Block)} returns true. It allows the
    /// existing state to be transferred from the old block to the new block
    /// instead of discarding it and creating a completely new state.
    ///
    /// Use {@link IBlockState} to read properties from the old state, then use
    /// {@link #okcore$getDefaultState()} and {@link IBlockState} to construct a state
    /// compatible with the new block.
    ///
    /// Example:
    /// When transitioning from an unlit furnace to a lit furnace, transfer
    /// compatible properties from the old furnace state to the new furnace state.
    ///
    /// ```java
    /// IBlockState newState = ((IBlockStateNative) newBlock).okcore$getDefaultState();
    ///
    /// newState = newState
    /// .withProperty(CUSTOM_PROPERTY, state.getValue(CUSTOM_PROPERTY))
    /// .withProperty(MetaProperty.INSTANCE, newMeta);
    ///
    /// return newState;
    /// ```
    ///
    /// Returning null preserves the existing state without applying migration.
    ///
    /// @param state the existing state before the block instance changes
    /// @param oldBlock the previous block instance
    /// @param newBlock the incoming block instance
    /// @param oldMeta the metadata of the previous block
    /// @param newMeta the requested metadata of the incoming block
    /// @return the migrated state, or null to preserve the existing state
    ///
    /// @see #okcore$isSameBlock(Block)
    /// @see #okcore$getInitialState(Block, int)
    default IBlockState okcore$onBlockChanged(IBlockState state, Block oldBlock, Block newBlock, int oldMeta,
        int newMeta) {
        return state.withProperty(BlockStateProperties.META, newMeta);
    }

    default IBlockState okcore$getStateForPlacement(World world, BlockPos pos, ForgeDirection facing, float hitX,
        float hitY, float hitZ, int meta, EntityLivingBase placer) {
        return this.okcore$getDefaultState()
            .withProperty(BlockStateProperties.META, meta);
    }
}
