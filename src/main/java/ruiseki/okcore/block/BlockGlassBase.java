package ruiseki.okcore.block;

import net.minecraft.block.BlockGlass;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import lombok.experimental.Delegate;
import ruiseki.okcore.block.property.BlockPropertyProviderComponent;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;
import ruiseki.okcore.item.IInformationProvider;

public class BlockGlassBase extends BlockGlass
    implements IBlockPropertyProvider, IBlockGui, IBlockBehaviors, IInformationProvider {

    @Delegate
    protected IBlockPropertyProvider propertyProvider = new BlockPropertyProviderComponent(this);

    private final BlockStateContainer stateContainer;
    private IBlockState defaultBlockState;

    /**
     * Make a new blockState instance.
     *
     * @param material         Material of this blockState.
     * @param ignoreSimilarity Whether neighbor blocks of the same type should connect/render seamlessly.
     */
    public BlockGlassBase(Material material, boolean ignoreSimilarity) {
        super(material, ignoreSimilarity);

        BlockStateContainer.Builder builder = new BlockStateContainer.Builder(this);
        this.okcore$createBlockStateDefinition(builder);
        this.stateContainer = builder.build();
        this.okcore$registerDefaultState(this.stateContainer.getBaseState());
    }

    @Override
    public void okcore$createBlockStateDefinition(BlockStateContainer.Builder builder) {
        builder.add(MetaProperty.INSTANCE);
    }

    @Override
    public BlockStateContainer okcore$getStateContainer() {
        return this.stateContainer;
    }

    @Override
    public void okcore$registerDefaultState(IBlockState state) {
        this.defaultBlockState = state;
    }

    @Override
    public IBlockState okcore$getDefaultState() {
        return this.defaultBlockState;
    }

    /**
     * Final vanilla entry point. Preserve superclass behavior, then dispatch
     * to the native-state behavior hook.
     */
    @Override
    public final boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        IBlockState state = BlockStateHelpers.getBlockState(world, x, y, z);
        return this.onBlockActivated(
            state,
            world,
            new BlockPos(x, y, z),
            player,
            ForgeDirection.getOrientation(side),
            hitX,
            hitY,
            hitZ);
    }

    @Override
    public boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        return super.onBlockActivated(
            world,
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            player,
            side.ordinal(),
            hitX,
            hitY,
            hitZ);
    }
}
