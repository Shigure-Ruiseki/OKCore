package ruiseki.okcore.block;

import java.util.Locale;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;

import lombok.experimental.Delegate;
import ruiseki.okcore.block.property.BlockPropertyProviderComponent;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.BlockStateProperties;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.DirectionProperty;
import ruiseki.okcore.block.state.property.listed.EnumProperty;
import ruiseki.okcore.datastructure.StringRepresentable;
import ruiseki.okcore.item.IInformationProvider;

/**
 * A 1.12/1.13-style door whose complete state is stored in OKCore's native
 * blockstate storage rather than encoded into the legacy 4-bit metadata.
 */
public class BlockDoorBase extends BlockDoor
    implements IBlockPropertyProvider, IBlockGui, IBlockBehaviors, IInformationProvider {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<EnumHingePosition> HINGE = EnumProperty.create("hinge", EnumHingePosition.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<EnumDoorHalf> HALF = EnumProperty.create("half", EnumDoorHalf.class);

    @Delegate
    protected IBlockPropertyProvider propertyProvider = new BlockPropertyProviderComponent(this);

    private final BlockStateContainer stateContainer;
    private IBlockState defaultBlockState;

    public Item item;

    public BlockDoorBase(Material material) {
        super(material);
        disableStats();

        BlockStateContainer.Builder builder = new BlockStateContainer.Builder(this);
        this.okcore$createBlockStateDefinition(builder);
        this.stateContainer = builder.build();
        this.okcore$registerDefaultState(this.stateContainer.getBaseState());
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

    @Override
    public void okcore$createBlockStateDefinition(BlockStateContainer.Builder builder) {
        IBlockBehaviors.super.okcore$createBlockStateDefinition(builder);
        builder.add(FACING, OPEN, HINGE, POWERED, HALF);
    }

    public static enum EnumDoorHalf implements StringRepresentable {

        UPPER,
        LOWER;

        public String toString() {
            return this.getName();
        }

        public String getSerializedName() {
            return this.toString()
                .toLowerCase(Locale.ROOT);
        }
    }

    public static enum EnumHingePosition implements StringRepresentable {

        LEFT,
        RIGHT;

        public String toString() {
            return this.getName();
        }

        public String getSerializedName() {
            return this.toString()
                .toLowerCase(Locale.ROOT);
        }
    }
}
