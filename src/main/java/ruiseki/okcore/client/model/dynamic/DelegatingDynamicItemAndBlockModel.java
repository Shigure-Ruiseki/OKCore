package ruiseki.okcore.client.model.dynamic;

import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.client.model.BakedModelQuadContext;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.helper.BlockStateHelpers;

/**
 * A dynamic model that can be used for items and blocks that delegates its blockstate.
 *
 * @author rubensworks
 */
public abstract class DelegatingDynamicItemAndBlockModel extends DynamicItemAndBlockModel {

    @Nullable
    protected final IBlockState blockState;
    @Nullable
    protected final ModelQuadFacing facing;
    protected final Random rand;

    @Nullable
    protected final IBlockAccess world;
    protected final int x;
    protected final int y;
    protected final int z;

    @Nullable
    protected final ItemStack itemStack;

    /**
     * Factory constructor.
     */
    protected DelegatingDynamicItemAndBlockModel() {
        super(true, false);

        this.blockState = null;
        this.facing = null;
        this.rand = new Random();

        this.world = null;
        this.x = 0;
        this.y = 0;
        this.z = 0;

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
        this.x = context.getX();
        this.y = context.getY();
        this.z = context.getZ();

        this.itemStack = null;
    }

    /**
     * Item rendering constructor.
     */
    protected DelegatingDynamicItemAndBlockModel(BakedModelQuadContext.Item context) {
        super(false, true);

        this.blockState = BlockStateHelpers.getBlockState(context);
        this.facing = null;
        this.rand = context.getRandom();

        this.world = null;
        this.x = 0;
        this.y = 0;
        this.z = 0;

        this.itemStack = context.getItemStack();
    }
}
