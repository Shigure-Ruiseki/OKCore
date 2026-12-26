package ruiseki.okcore.block;

import java.util.Locale;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.ApiStatus.OverrideOnly;

import lombok.experimental.Delegate;
import ruiseki.okcore.block.property.BlockPropertyProviderComponent;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.BlockStateProperties;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.DirectionProperty;
import ruiseki.okcore.block.state.property.listed.EnumProperty;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.datastructure.StringRepresentable;
import ruiseki.okcore.helper.BlockStateHelpers;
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

    // isPassable
    @Override
    public boolean getBlocksMovement(IBlockAccess worldIn, int x, int y, int z) {
        return isOpen(worldIn, new BlockPos(x, y, z));
    }

    private int getCloseSound() {
        return 1003;
    }

    private int getOpenSound() {
        return 1003;
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        if (this.getMaterial() == Material.iron) {
            return false;
        } else {
            BlockPos blockpos = state.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
            IBlockState iblockstate = pos.equals(blockpos) ? state : BlockStateHelpers.getBlockState(worldIn, blockpos);
            if (iblockstate.getBlock() != this) {
                return false;
            } else {
                state = iblockstate.cycleProperty(OPEN);
                BlockStateHelpers.setBlockState(worldIn, blockpos, state, 10);
                blockpos.markBlockRangeForRenderUpdate(worldIn, pos);
                worldIn.playAuxSFXAtEntity(
                    playerIn,
                    ((Boolean) state.getValue(OPEN)).booleanValue() ? this.getOpenSound() : this.getCloseSound(),
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    0);
                return true;
            }
        }
    }

    public void toggleDoor(World worldIn, BlockPos pos, boolean open) {
        IBlockState iblockstate = BlockStateHelpers.getBlockState(worldIn, pos);
        if (iblockstate.getBlock() == this) {
            BlockPos blockpos = iblockstate.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
            IBlockState iblockstate1 = pos == blockpos ? iblockstate
                : BlockStateHelpers.getBlockState(worldIn, blockpos);
            if (iblockstate1.getBlock() == this && ((Boolean) iblockstate1.getValue(OPEN)) != open) {
                BlockStateHelpers
                    .setBlockState(worldIn, blockpos, iblockstate1.withProperty(OPEN, Boolean.valueOf(open)), 10);
                blockpos.markBlockRangeForRenderUpdate(worldIn, pos);
                worldIn.playAuxSFXAtEntity(
                    (EntityPlayer) null,
                    open ? this.getOpenSound() : this.getCloseSound(),
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    0);
            }
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn) {
        if (state.getValue(HALF) == EnumDoorHalf.UPPER) {
            BlockPos blockpos = pos.down();
            IBlockState iblockstate = BlockStateHelpers.getBlockState(worldIn, blockpos);

            if (iblockstate.getBlock() != this) {
                pos.setBlockToAir(worldIn);
            } else if (blockIn != this) {
                iblockstate.neighborChanged(worldIn, blockpos, blockIn);
            }
        } else {

            boolean flag1 = false;
            BlockPos blockpos1 = pos.up();
            IBlockState iblockstate1 = BlockStateHelpers.getBlockState(worldIn, blockpos1);

            if (iblockstate1.getBlock() != this) {
                pos.setBlockToAir(worldIn);
                flag1 = true;
            }

            if (!BlockStateHelpers.getBlockState(worldIn, pos.down())
                .isSideSolid(worldIn, pos.down(), ForgeDirection.UP)) {
                pos.setBlockToAir(worldIn);
                flag1 = true;

                if (iblockstate1.getBlock() == this) {
                    blockpos1.setBlockToAir(worldIn);
                }
            }

            if (flag1) {
                if (!worldIn.isRemote) {
                    // this.dropBlockAsItem(worldIn, pos, state, 0);
                }
            }
        }
    }

    public static boolean isOpen(IBlockAccess worldIn, BlockPos pos) {
        return BlockStateHelpers.getBlockState(worldIn, pos)
            .getValue(OPEN);
    }

    public static ForgeDirection getFacing(IBlockAccess worldIn, BlockPos pos) {
        return BlockStateHelpers.getBlockState(worldIn, pos)
            .getValue(FACING);
    }

    public static enum EnumDoorHalf implements StringRepresentable {

        UPPER,
        LOWER;

        @Override
        public String toString() {
            return this.getSerializedName();
        }

        @Override
        public String getSerializedName() {
            return this.toString()
                .toLowerCase(Locale.ROOT);
        }
    }

    public static enum EnumHingePosition implements StringRepresentable {

        LEFT,
        RIGHT;

        @Override
        public String toString() {
            return this.getSerializedName();
        }

        @Override
        public String getSerializedName() {
            return this.toString()
                .toLowerCase(Locale.ROOT);
        }
    }

    // Map, Final, Deprecated

    @Override
    @Deprecated
    @OverrideOnly
    public final boolean onBlockActivated(World worldIn, int x, int y, int z, EntityPlayer player, int side, float subX,
        float subY, float subZ) {
        BlockPos pos = new BlockPos(x, y, z);
        return this.onBlockActivated(
            worldIn,
            pos,
            BlockStateHelpers.getBlockState(worldIn, pos),
            player,
            ForgeDirection.getOrientation(side),
            subX,
            subY,
            subZ);
    }

    @Override
    @Deprecated
    @OverrideOnly
    public final void onNeighborBlockChange(World worldIn, int x, int y, int z, Block neighbor) {
        BlockPos pos = new BlockPos(x, y, z);
        this.neighborChanged(BlockStateHelpers.getBlockState(worldIn, pos), worldIn, pos, neighbor);
    }

    @Override
    @Deprecated
    @OverrideOnly
    public final int quantityDropped(int meta, int fortune, Random random) {
        return this.quantityDropped(this.okcore$getStateFromMeta(meta), fortune, random);
    }

    // toggleDoor
    @Override
    @Deprecated
    @OverrideOnly
    public final void func_150014_a(World world, int x, int y, int z, boolean open) {
        this.toggleDoor(world, new BlockPos(x, y, z), open);
    }
}
