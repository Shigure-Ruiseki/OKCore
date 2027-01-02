package ruiseki.okcore.block;

import net.minecraft.block.BlockGlass;
import net.minecraft.block.material.Material;

import lombok.experimental.Delegate;
import ruiseki.okcore.block.property.BlockPropertyProviderComponent;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.item.IInformationProvider;

public class BlockGlassBase extends BlockGlass
    implements IBlockPropertyProvider, IBlockGui, IBlockStateNative, IInformationProvider {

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

}
