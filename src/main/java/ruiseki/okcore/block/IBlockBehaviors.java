package ruiseki.okcore.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import ruiseki.okcore.block.state.BlockStateProperties;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.datastructure.NonNullList;

/**
 * Internal hooks for block behaviors that operate on OKCore's native block
 * state representation.
 *
 * <p>
 * Vanilla block callbacks are delegated through final bridge methods in the
 * OKCore base block classes. Implementations should override the corresponding
 * state-oriented methods instead of the vanilla callbacks.
 * </p>
 */
public interface IBlockBehaviors extends IBlockStateNative {

    /**
     * Called when a player activates this block.
     *
     * <p>
     * Replaces
     * {@link Block#onBlockActivated(World, int, int, int, EntityPlayer, int, float, float, float)}
     * and provides access to the native block state, block position, and clicked
     * face.
     * </p>
     *
     * @param world  the world containing the block
     * @param pos    the position of the activated block
     * @param state  the native block state at the activated position
     * @param player the player performing the activation
     * @param side   the face of the block that was clicked
     * @param hitX   the local X coordinate of the hit
     * @param hitY   the local Y coordinate of the hit
     * @param hitZ   the local Z coordinate of the hit
     * @return {@code true} if the activation was handled; {@code false} otherwise
     */
    default boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        return false;
    }

    /**
     * Called when a neighboring block changes.
     *
     * <p>
     * Replaces
     * {@link Block#onNeighborBlockChange(World, int, int, int, Block)} and
     * provides access to the current block state and position.
     * </p>
     *
     * @param state   the current block state
     * @param worldIn the world containing the block
     * @param pos     the position of the block
     * @param blockIn the neighboring block that changed
     */
    default void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn) {}

    /**
     * Returns the number of items dropped by this block.
     *
     * <p>
     * Replaces {@link Block#quantityDroppedWithBonus(int, Random)} and
     * provides access to the native block state.
     * </p>
     *
     * @param state   the block state being harvested
     * @param fortune the Fortune level of the harvesting tool
     * @param random  the random number generator used to determine the drop count
     * @return the number of items to drop
     */
    default int quantityDropped(IBlockState state, int fortune, Random random) {
        return this.asBlock()
            .quantityDroppedWithBonus(fortune, random);
    }

    /**
     * Returns the item dropped by this block.
     *
     * <p>
     * Replaces {@link Block#getItemDropped(int, Random, int)} and
     * provides access to the native block state.
     * </p>
     *
     * @param state   the block state being harvested
     * @param rand    the random number generator
     * @param fortune the Fortune level of the harvesting tool
     * @return the dropped item, or {@code null} if no item should be dropped
     */
    default Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Item.getItemFromBlock(this.asBlock());
    }

    /**
     * Adds this block's drops to the provided list.
     *
     * @param drops   the list to which the drops are added
     * @param world   the world containing the block
     * @param pos     the position of the block
     * @param state   the block state being harvested
     * @param fortune the Fortune level of the harvesting tool
     */
    default void getDrops(NonNullList<ItemStack> drops, World world, BlockPos pos, IBlockState state, int fortune) {
        int count = quantityDropped(state, fortune, world.rand);
        for (int i = 0; i < count; i++) {
            Item item = this.getItemDropped(state, world.rand, fortune);
            if (item != null) {
                drops.add(new ItemStack(item, 1, this.damageDropped(state)));
            }
        }
    }

    /**
     * Adds this block's drops to the provided list.
     *
     * <p>
     * Replaces {@link Block#getDrops(World, int, int, int, int, int)}
     * and provides access to the native block state and block position.
     * </p>
     */
    default List<ItemStack> getDrops(World world, BlockPos pos, IBlockState state, int fortune) {
        NonNullList<ItemStack> ret = NonNullList.create();
        this.getDrops(ret, world, pos, state, fortune);
        return ret;
    }

    default void dropBlockAsItem(World worldIn, BlockPos pos, IBlockState state, int fortune) {
        this.dropBlockAsItemWithChance(worldIn, pos, state, 1.0F, fortune);
    }

    /**
     * Drops this block's items into the world as item entities, subject to the
     * specified drop chance.
     *
     * <p>
     * Replaces
     * {@link Block#dropBlockAsItemWithChance(World, BlockPos, IBlockState, float, int)}
     * and provides access to OKCore's native block state.
     * </p>
     *
     * <p>
     * Fires the Forge block harvesting event before spawning drops. Drops are
     * suppressed on the client and while block snapshots are being restored to
     * prevent item duplication.
     * </p>
     *
     * @param worldIn the world containing the block
     * @param pos     the position of the block
     * @param state   the native block state being harvested
     * @param chance  the initial probability of each item stack being dropped
     * @param fortune the Fortune level of the harvesting tool
     */
    default void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune) {
        if (!worldIn.isRemote && !worldIn.restoringBlockSnapshots) // do not drop items while restoring blockstates,
                                                                   // prevents item dupe
        {
            List<ItemStack> drops = this.getDrops(worldIn, pos, state, fortune); // use the old method until it
                                                                                 // gets removed, for backward
                                                                                 // compatibility
            chance = ForgeEventFactory.fireBlockHarvesting(
                new ArrayList<>(drops),
                worldIn,
                state.getBlock(),
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                state.getValue(BlockStateProperties.META),
                fortune,
                chance,
                false,
                this.asBlock().harvesters.get());

            for (ItemStack drop : drops) {
                if (worldIn.rand.nextFloat() <= chance) {
                    this.asBlock()
                        .dropBlockAsItem(worldIn, pos.getX(), pos.getY(), pos.getZ(), drop);
                }
            }
        }
    }

    /**
     * Returns the metadata value of the dropped item.
     *
     * <p>
     * Replaces {@link Block#damageDropped(int)}.
     * </p>
     *
     * @param state the block state being harvested
     * @return the metadata value of the dropped item
     */
    default int damageDropped(IBlockState state) {
        return 0;
    }

    private Block asBlock() {
        return (Block) this;
    }
}
