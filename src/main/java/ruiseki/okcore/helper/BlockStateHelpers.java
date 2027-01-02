package ruiseki.okcore.helper;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualProperty;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.api.blockstate.StateProperty;
import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.datastructure.BlockPos;

/** Convenience accessors for GTNHLib's block-state API. */
public final class BlockStateHelpers {

    private BlockStateHelpers() {}

    public static BlockState getAirState() {
        return BlockStates.AIR;
    }

    public static BlockState getBlockState(IBlockAccess access, int x, int y, int z) {
        return BlockStates.getState(access, x, y, z);
    }

    public static BlockState getBlockState(IBlockAccess access, BlockPos pos) {
        return getBlockState(access, pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean setBlockState(World world, int x, int y, int z, @Nullable BlockState state, int flags) {
        return state != null && BlockStates.setState(world, x, y, z, state, flags);
    }

    public static boolean setBlockState(World world, BlockPos pos, @Nullable BlockState state) {
        return setBlockState(world, pos.getX(), pos.getY(), pos.getZ(), state, 3);
    }

    public static boolean setBlockState(World world, BlockPos pos, @Nullable BlockState state, int flags) {
        return setBlockState(world, pos.getX(), pos.getY(), pos.getZ(), state, flags);
    }

    public static boolean setBlockState(World world, int x, int y, int z, @Nullable BlockState state) {
        return setBlockState(world, x, y, z, state, 3);
    }

    public static BlockState getBlockState(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return BlockStates.AIR;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block == null) return BlockStates.AIR;
        return BlockStates.getState(
            block,
            stack.getItem()
                .getMetadata(stack.getItemDamage()));
    }

    public static BlockState getBlockState(ItemStack stack, @Nullable World world,
        @Nullable EntityLivingBase livingBase) {
        return getBlockState(stack);
    }

    public static @Nullable BlockState getBlockState(BakedModelQuadContext context) {
        if (context instanceof BakedModelQuadContext.World world) {
            return getBlockState(world.getWorld(), world.getX(), world.getY(), world.getZ());
        }
        if (context instanceof ItemModelContext item) {
            return getBlockState(item.getItemStack());
        }
        if (context instanceof BakedModelQuadContext.Item item) {
            return getBlockState(item.getItemStack());
        }
        return null;
    }

    public static ContextualState getContextualState(BakedModelQuadContext context) {
        if (context instanceof BakedModelQuadContext.World world) {
            return BlockStates.getContextualState(world.getWorld(), world.getX(), world.getY(), world.getZ());
        }
        if (context instanceof ItemModelContext item) {
            return BlockStates.getContextualState(item.getItemStack());
        }
        if (context instanceof BakedModelQuadContext.Item item) {
            return BlockStates.getContextualState(item.getItemStack());
        }
        return BlockStates.getContextualState(BlockStates.AIR);
    }

    public static Map<String, String> getPropertyMap(BlockState state) {
        return getPropertyMap(BlockStates.getContextualState(state));
    }

    public static Map<String, String> getPropertyMap(ContextualState state) {
        Map<String, String> values = new LinkedHashMap<>();
        for (StateProperty<?> property : state.getState()
            .getDefinition()
            .getStateProperties()) {
            addValue(values, property, state);
        }
        for (ContextualProperty<?> property : state.getState()
            .getDefinition()
            .getContextualProperties()) {
            addValue(values, property, state);
        }
        return values;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static void addValue(Map<String, String> values, BlockProperty property, ContextualState state) {
        values.put(property.getName(), state.getValueName(property));
    }
}
