package ruiseki.okcore.helper;

import java.util.Map;
import java.util.Optional;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.blockstate.core.BlockProperty;
import com.gtnewhorizon.gtnhlib.blockstate.core.BlockPropertyTrait;
import com.gtnewhorizon.gtnhlib.blockstate.registry.BlockPropertyRegistry;
import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;

import ruiseki.okcore.block.state.BlockStateStorage;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateIBA;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.datastructure.BlockPos;

public class BlockStateHelpers {

    public static IBlockState getAirState() {
        return ((IBlockStateNative) Blocks.air).okcore$getDefaultState();
    }

    public static void registerGTNHProperty(Block block, BlockProperty<?> property) {
        BlockPropertyRegistry.registerProperty(block, property);
        Item item = Item.getItemFromBlock(block);
        if (item instanceof ItemBlock && property.hasTrait(BlockPropertyTrait.SupportsStacks)) {
            BlockPropertyRegistry.registerProperty(item, property);
        }
    }

    public static IBlockState getBlockState(IBlockAccess state, int x, int y, int z) {
        return getBlockState(state, new BlockPos(x, y, z));
    }

    public static IBlockState getBlockState(IBlockAccess access, BlockPos pos) {
        Block block = pos.getBlock(access);
        if (!(block instanceof IBlockStateNative nativeBlock)) return getAirState();
        IBlockState state = nativeBlock.okcore$getDefaultState();
        BlockStateStorage storage = IBlockStateIBA.get(access, pos);
        if (storage != null) {
            IBlockState storedState = storage.getBlockState(pos);
            if (storedState != null) state = storedState;
        }
        return state.resolveUnlistedProperties(access, pos);
    }

    public static boolean setBlockState(World access, int x, int y, int z, @Nullable IBlockState state, int flags) {
        return setBlockState(access, new BlockPos(x, y, z), state, flags);
    }

    public static boolean setBlockState(World access, BlockPos pos, @Nullable IBlockState state) {
        return setBlockState(access, pos, state, 3);
    }

    public static boolean setBlockState(World access, int x, int y, int z, @Nullable IBlockState state) {
        return setBlockState(access, new BlockPos(x, y, z), state);
    }

    public static boolean setBlockState(World world, BlockPos pos, @Nullable IBlockState newState, int flags) {
        ExtendedBlockStorage ebs = EBSHelpers.getEBS(world, pos);
        if (ebs == null) return false;

        if (newState == null) {
            BlockStateStorage storage = BlockStateStorage.getStorage(ebs, false);
            if (storage != null) {
                storage.setBlockState(pos, null);
                if (storage.isEmpty()) {
                    BlockStateStorage.removeStorage(ebs);
                }
            }
            return pos.setBlockToAir(world);
        }

        if (!(newState.getBlock() instanceof IBlockStateNative nativeBlock)) return false;

        Block newBlock = nativeBlock.okcore$getBlockFromState(newState);
        int newMeta = nativeBlock.okcore$getMetaFromState(newState);
        Block oldBlock = pos.getBlock(world);
        boolean sameLogical = oldBlock instanceof IBlockStateNative oldNative && oldNative.okcore$isSameBlock(newBlock);

        // Same logical block: persist first so MixinChunk's onBlockChanged()
        // receives the caller state and can migrate it. Do not write again
        // after setBlock, or the callback result would be overwritten.
        // Different logical block: persist after setBlock. MixinChunk clears
        // the outgoing entry and installs an initial state; writing first
        // would be treated as the old block's state and discarded.
        if (sameLogical) {
            persistListedState(ebs, pos, newState);
        }

        // Apply unlisted properties to the world.
        for (Map.Entry<IUnlistedProperty<?>, Optional<?>> entry : newState.getUnlistedProperties()
            .entrySet()) {
            Optional<?> optional = entry.getValue();
            if (optional.isEmpty()) continue;
            ((IUnlistedProperty) entry.getKey()).setValue(world, pos, optional.get());
        }

        pos.setBlock(world, newBlock, newMeta, flags & ~2);

        if (!sameLogical) {
            persistListedState(EBSHelpers.getEBS(world, pos), pos, newState);
        }

        // Notify save state to chunk.
        pos.getChunk(world)
            .setChunkModified();

        if ((flags & 2) != 0) {
            pos.markBlockForUpdate(world);
        }

        return true;
    }

    private static void persistListedState(ExtendedBlockStorage ebs, BlockPos pos, IBlockState newState) {
        BlockStateStorage storage = BlockStateStorage.getStorage(ebs, BlockStateStorage.shouldStore(newState));
        if (storage == null) return;
        storage.setBlockState(pos, newState);
        if (storage.isEmpty()) {
            BlockStateStorage.removeStorage(ebs);
        }
    }

    @Nullable
    public static IBlockState getBlockState(ItemStack stack) {
        return getBlockState(stack, null, null);
    }

    @Nullable
    public static IBlockState getBlockState(ItemStack stack, @Nullable World world,
        @Nullable EntityLivingBase livingBase) {
        if (ItemHelpers.isEmpty(stack, false)) return getAirState();
        if (!(ItemHelpers.getItem(stack) instanceof ItemBlock itemBlock)) return getAirState();
        if (!(itemBlock.field_150939_a instanceof IBlockStateNative nativeBlock)) return getAirState();
        return nativeBlock.okcore$getDefaultState()
            .resolveUnlistedProperties(stack, world, livingBase);
    }

    public static @Nullable IBlockState getBlockState(BakedModelQuadContext context) {
        if (context instanceof BakedModelQuadContext.World world) {
            return getBlockState(world.getWorld(), world.getX(), world.getY(), world.getZ());
        }
        if (context instanceof ItemModelContext item) {
            return getBlockState(item.getItemStack(), item.getWorld(), item.getEntity());
        }
        if (context instanceof BakedModelQuadContext.Item item) {
            return getBlockState(item.getItemStack());
        }
        return null;
    }
}
