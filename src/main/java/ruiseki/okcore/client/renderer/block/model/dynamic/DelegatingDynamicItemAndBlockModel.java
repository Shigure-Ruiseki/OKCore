package ruiseki.okcore.client.renderer.block.model.dynamic;

import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockState;
import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

import ruiseki.okcore.client.renderer.block.model.item.ItemModelContext;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;

/**
 * A dynamic model that can be used for items and blocks that delegates its blockstate.
 *
 * @author rubensworks
 */
public abstract class DelegatingDynamicItemAndBlockModel extends DynamicItemAndBlockModel {

    @Nullable
    protected final BlockState blockState;
    @Nullable
    protected final ModelQuadFacing facing;
    protected final Random rand;

    @Nullable
    protected final IBlockAccess world;
    protected final BlockPos pos;

    @Nullable
    protected final ItemStack itemStack;

    /**
     * Factory constructor.
     */
    protected DelegatingDynamicItemAndBlockModel() {
        super(true, true);

        this.blockState = null;
        this.facing = null;
        this.rand = new Random();

        this.world = null;
        this.pos = null;

        this.itemStack = null;
    }

    /**
     * Block rendering constructor.
     */
    protected DelegatingDynamicItemAndBlockModel(BakedModelQuadContext.World context) {
        super(false, false);

        this.blockState = BlockStateHelpers.getBlockState(context);
        this.facing = context.getQuadFacing();
        this.rand = context.getRandom();

        this.world = context.getWorld();
        this.pos = new BlockPos(context.getX(), context.getY(), context.getZ());

        this.itemStack = null;
    }

    /**
     * Item rendering constructor.
     */
    protected DelegatingDynamicItemAndBlockModel(ItemModelContext context) {
        super(false, true);

        this.blockState = null;
        this.facing = null;
        this.rand = context.getRandom();

        this.world = null;
        this.pos = null;

        this.itemStack = context.getItemStack();
    }
}
