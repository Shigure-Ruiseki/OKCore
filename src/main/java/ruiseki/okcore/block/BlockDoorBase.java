package ruiseki.okcore.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.IconFlipped;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import lombok.experimental.Delegate;
import ruiseki.okcore.block.property.BlockPropertyProviderComponent;
import ruiseki.okcore.block.property.IBlockPropertyProvider;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.IBlockStateNative;
import ruiseki.okcore.block.state.property.listed.AbstractListedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.EnumProperty;
import ruiseki.okcore.datastructure.BlockPos;
import ruiseki.okcore.helper.BlockStateHelpers;
import ruiseki.okcore.item.IInformationProvider;

/**
 * A 1.12/1.13-style door whose complete state is stored in OKCore's native
 * blockstate storage rather than encoded into the legacy 4-bit metadata.
 */
public class BlockDoorBase extends BlockDoor
    implements IBlockPropertyProvider, IBlockGui, IBlockBehaviors, IInformationProvider {

    public enum DoorHalf {
        LOWER,
        UPPER
    }

    public enum DoorHinge {
        LEFT,
        RIGHT
    }

    public static final AbstractListedProperty<ForgeDirection> FACING = new HorizontalDirectionProperty("facing");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final EnumProperty<DoorHinge> HINGE = EnumProperty.create("hinge", DoorHinge.class);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final EnumProperty<DoorHalf> HALF = EnumProperty.create("half", DoorHalf.class);

    private static final float THICKNESS = 0.1875F;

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
    public void okcore$createBlockStateDefinition(BlockStateContainer.Builder builder) {
        builder.add(FACING, OPEN, HINGE, POWERED, HALF);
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
     * Door state is persisted in BlockStateStorage. Legacy metadata is always
     * zero and is deliberately not used to encode any door property.
     */
    @Override
    public int okcore$getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState okcore$getInitialState(Block block, int meta) {
        return this.okcore$getDefaultState();
    }

    @Override
    public IBlockState okcore$getStateForPlacement(World world, BlockPos pos, ForgeDirection facing, float hitX,
        float hitY, float hitZ, int meta, net.minecraft.entity.EntityLivingBase placer) {
        return this.okcore$getDefaultState().withProperty(FACING, horizontalFacing(facing));
    }

    /** Returns the stored half state without synthesizing properties from its partner. */
    private IBlockState getStoredDoorState(IBlockAccess world, int x, int y, int z) {
        return BlockStateHelpers.getBlockState(world, x, y, z);
    }

    /**
     * Returns the actual door state. The lower half owns FACING/OPEN and the
     * upper half owns HINGE/POWERED, so merge the partner's properties exactly
     * as vanilla BlockDoor#getActualState does.
     */
    public IBlockState getDoorState(IBlockAccess world, int x, int y, int z) {
        IBlockState state = this.getStoredDoorState(world, x, y, z);
        if (state.getBlock() != this) return state;

        if (state.getValue(HALF) == DoorHalf.LOWER) {
            if (world.getBlock(x, y + 1, z) == this) {
                IBlockState upper = this.getStoredDoorState(world, x, y + 1, z);
                state = state.withProperty(HINGE, upper.getValue(HINGE))
                    .withProperty(POWERED, upper.getValue(POWERED));
            }
        } else if (world.getBlock(x, y - 1, z) == this) {
            IBlockState lower = this.getStoredDoorState(world, x, y - 1, z);
            state = state.withProperty(FACING, lower.getValue(FACING))
                .withProperty(OPEN, lower.getValue(OPEN));
        }
        return state;
    }

    /** Writes only the properties owned by the lower half. */
    private void setLowerDoorState(World world, int x, int y, int z, IBlockState actualState, int flags) {
        IBlockState lower = this.okcore$getDefaultState()
            .withProperty(FACING, actualState.getValue(FACING))
            .withProperty(OPEN, actualState.getValue(OPEN))
            .withProperty(HALF, DoorHalf.LOWER);
        BlockStateHelpers.setBlockState(world, x, y, z, lower, flags);
    }

    /** Writes only the properties owned by the upper half. */
    private void setUpperDoorState(World world, int x, int y, int z, IBlockState actualState, int flags) {
        IBlockState upper = this.okcore$getDefaultState()
            .withProperty(HINGE, actualState.getValue(HINGE))
            .withProperty(POWERED, actualState.getValue(POWERED))
            .withProperty(HALF, DoorHalf.UPPER);
        BlockStateHelpers.setBlockState(world, x, y, z, upper, flags);
    }

    /** Writes both halves when placing or reconstructing a complete door. */
    private void setDoorState(World world, int x, int lowerY, int z, IBlockState actualState, int flags) {
        this.setLowerDoorState(world, x, lowerY, z, actualState, flags);
        this.setUpperDoorState(world, x, lowerY + 1, z, actualState, flags);
        world.markBlockRangeForRenderUpdate(x, lowerY, z, x, lowerY + 1, z);
    }

    private void setDoorState(World world, int x, int lowerY, int z, IBlockState actualState) {
        this.setDoorState(world, x, lowerY, z, actualState, 2);
    }

    /** Faithful port of ItemDoor.placeDoor from Minecraft 1.12.2. */
    public void placeDoor(World world, int x, int y, int z, ForgeDirection facing, boolean rightHinge) {
        facing = horizontalFacing(facing);
        ForgeDirection left = leftOf(facing);
        ForgeDirection right = rightOf(facing);

        int leftSupport = solidCount(world, x + left.offsetX, y, z + left.offsetZ);
        int rightSupport = solidCount(world, x + right.offsetX, y, z + right.offsetZ);
        boolean leftDoor = isDoorAt(world, x + left.offsetX, y, z + left.offsetZ)
            || isDoorAt(world, x + left.offsetX, y + 1, z + left.offsetZ);
        boolean rightDoor = isDoorAt(world, x + right.offsetX, y, z + right.offsetZ)
            || isDoorAt(world, x + right.offsetX, y + 1, z + right.offsetZ);

        if ((!leftDoor || rightDoor) && rightSupport <= leftSupport) {
            if (rightDoor && !leftDoor || rightSupport < leftSupport) {
                rightHinge = false;
            }
        } else {
            rightHinge = true;
        }

        boolean powered = world.isBlockIndirectlyGettingPowered(x, y, z)
            || world.isBlockIndirectlyGettingPowered(x, y + 1, z);
        IBlockState state = this.okcore$getDefaultState()
            .withProperty(FACING, facing)
            .withProperty(HINGE, rightHinge ? DoorHinge.RIGHT : DoorHinge.LEFT)
            .withProperty(POWERED, powered)
            .withProperty(OPEN, powered);

        this.setDoorState(world, x, y, z, state, 2);
        world.notifyBlocksOfNeighborChange(x, y, z, this);
        world.notifyBlocksOfNeighborChange(x, y + 1, z, this);
    }

    /** Compatibility overload for callers that do not provide the placement hit position. */
    public void placeDoor(World world, int x, int y, int z, ForgeDirection facing) {
        this.placeDoor(world, x, y, z, facing, false);
    }

    private static int solidCount(World world, int x, int y, int z) {
        int count = 0;
        if (world.getBlock(x, y, z).isNormalCube()) count++;
        if (world.getBlock(x, y + 1, z).isNormalCube()) count++;
        return count;
    }

    private boolean isDoorAt(World world, int x, int y, int z) {
        return world.getBlock(x, y, z) == this;
    }

    private static ForgeDirection horizontalFacing(ForgeDirection direction) {
        return switch (direction) {
            case NORTH, SOUTH, EAST, WEST -> direction;
            default -> ForgeDirection.NORTH;
        };
    }

    private static ForgeDirection leftOf(ForgeDirection facing) {
        return switch (facing) {
            case NORTH -> ForgeDirection.WEST;
            case SOUTH -> ForgeDirection.EAST;
            case EAST -> ForgeDirection.NORTH;
            case WEST -> ForgeDirection.SOUTH;
            default -> ForgeDirection.WEST;
        };
    }

    private static ForgeDirection rightOf(ForgeDirection facing) {
        return switch (facing) {
            case NORTH -> ForgeDirection.EAST;
            case SOUTH -> ForgeDirection.WEST;
            case EAST -> ForgeDirection.SOUTH;
            case WEST -> ForgeDirection.NORTH;
            default -> ForgeDirection.EAST;
        };
    }

    private int getLowerY(IBlockAccess world, int x, int y, int z) {
        return this.getStoredDoorState(world, x, y, z).getValue(HALF) == DoorHalf.UPPER ? y - 1 : y;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return this.field_150016_b[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        if (side == 0 || side == 1) return this.field_150016_b[0];

        IBlockState state = this.getDoorState(world, x, y, z);
        ForgeDirection facing = state.getValue(FACING);
        boolean open = state.getValue(OPEN);
        boolean upper = state.getValue(HALF) == DoorHalf.UPPER;
        boolean rightHinge = state.getValue(HINGE) == DoorHinge.RIGHT;
        boolean flip;

        if (open) {
            flip = side == openSide(facing);
        } else {
            flip = side == closedSide(facing);
            if (rightHinge) flip = !flip;
        }

        IIcon[] icons = upper ? this.field_150017_a : this.field_150016_b;
        return icons[flip ? 1 : 0];
    }

    private static int closedSide(ForgeDirection facing) {
        return switch (facing) {
            case EAST -> 5;
            case NORTH -> 3;
            case WEST -> 4;
            case SOUTH -> 2;
            default -> 5;
        };
    }

    private static int openSide(ForgeDirection facing) {
        return switch (facing) {
            case EAST -> 2;
            case NORTH -> 5;
            case WEST -> 3;
            case SOUTH -> 4;
            default -> 2;
        };
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, int x, int y, int z) {
        return this.getDoorState(world, x, y, z).getValue(OPEN);
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 7;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        IBlockState state = this.getDoorState(world, x, y, z);
        ForgeDirection facing = state.getValue(FACING);
        boolean open = state.getValue(OPEN);
        boolean rightHinge = state.getValue(HINGE) == DoorHinge.RIGHT;

        float minX = 0.0F;
        float minZ = 0.0F;
        float maxX = 1.0F;
        float maxZ = 1.0F;

        if (!open) {
            switch (facing) {
                case EAST -> maxX = THICKNESS;
                case NORTH -> maxZ = THICKNESS;
                case WEST -> minX = 1.0F - THICKNESS;
                case SOUTH -> minZ = 1.0F - THICKNESS;
                default -> maxX = THICKNESS;
            }
        } else {
            switch (facing) {
                case EAST -> {
                    if (rightHinge) minZ = 1.0F - THICKNESS;
                    else maxZ = THICKNESS;
                }
                case NORTH -> {
                    if (rightHinge) maxX = THICKNESS;
                    else minX = 1.0F - THICKNESS;
                }
                case WEST -> {
                    if (rightHinge) maxZ = THICKNESS;
                    else minZ = 1.0F - THICKNESS;
                }
                case SOUTH -> {
                    if (rightHinge) minX = 1.0F - THICKNESS;
                    else maxX = THICKNESS;
                }
                default -> maxX = THICKNESS;
            }
        }

        this.setBlockBounds(minX, 0.0F, minZ, maxX, 1.0F, maxZ);
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3 start, Vec3 end) {
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return super.collisionRayTrace(world, x, y, z, start, end);
    }

    @Override
    public final boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side,
        float hitX, float hitY, float hitZ) {
        // BlockDoor's vanilla implementation toggles legacy metadata. Preserve
        // its iron-door behavior, but never invoke that metadata path for native wooden doors.
        boolean vanillaResult = this.blockMaterial == Material.iron
            && super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        IBlockState state = BlockStateHelpers.getBlockState(world, x, y, z);
        boolean behaviorResult = this.onBlockActivated(
            state, world, new BlockPos(x, y, z), player, ForgeDirection.getOrientation(side), hitX, hitY, hitZ);
        return vanillaResult || behaviorResult;
    }

    @Override
    public boolean onBlockActivated(IBlockState state, World world, BlockPos pos, EntityPlayer player,
        ForgeDirection side, float hitX, float hitY, float hitZ) {
        if (this.blockMaterial == Material.iron) return false;

        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        int lowerY = this.getLowerY(world, x, y, z);
        IBlockState lower = this.getDoorState(world, x, lowerY, z);
        IBlockState toggled = lower.withProperty(OPEN, !lower.getValue(OPEN));
        this.setLowerDoorState(world, x, lowerY, z, toggled, 10);
        world.markBlockRangeForRenderUpdate(x, lowerY, z, x, y, z);
        world.playAuxSFXAtEntity(player, 1003, x, y, z, 0);
        return true;
    }

    /**
     * Updates the open state in response to redstone power.
     */
    @Override
    public void func_150014_a(World world, int x, int y, int z, boolean powered) {
        int lowerY = this.getLowerY(world, x, y, z);
        IBlockState lower = this.getDoorState(world, x, lowerY, z);
        IBlockState upper = this.getStoredDoorState(world, x, lowerY + 1, z);

        // Vanilla gates the transition on the upper-half POWERED property.
        if (upper.getValue(POWERED) == powered) return;

        this.setUpperDoorState(
            world,
            x,
            lowerY + 1,
            z,
            upper.withProperty(POWERED, powered),
            2);

        if (lower.getValue(OPEN) != powered) {
            this.setLowerDoorState(
                world,
                x,
                lowerY,
                z,
                lower.withProperty(OPEN, powered),
                2);
            world.markBlockRangeForRenderUpdate(x, lowerY, z, x, lowerY, z);
            world.playAuxSFXAtEntity(null, 1003, x, y, z, 0);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        IBlockState state = this.getDoorState(world, x, y, z);
        boolean upper = state.getValue(HALF) == DoorHalf.UPPER;

        if (!upper) {
            boolean missingUpper = world.getBlock(x, y + 1, z) != this;
            boolean missingSupport = !World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);

            if (missingUpper || missingSupport) {
                // Resolve drops while the lower state is still available.
                if (!world.isRemote) this.dropBlockAsItem(world, x, y, z, 0, 0);
                world.setBlockToAir(x, y, z);
                if (world.getBlock(x, y + 1, z) == this) {
                    world.setBlockToAir(x, y + 1, z);
                }
                return;
            }

            boolean powered = world.isBlockIndirectlyGettingPowered(x, y, z)
                || world.isBlockIndirectlyGettingPowered(x, y + 1, z);
            if ((powered || neighbor.canProvidePower()) && neighbor != this) {
                this.func_150014_a(world, x, y, z, powered);
            }
        } else {
            if (world.getBlock(x, y - 1, z) != this) {
                world.setBlockToAir(x, y, z);
            } else if (neighbor != this) {
                this.onNeighborBlockChange(world, x, y - 1, z, neighbor);
            }
        }
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>(1);
        if (this.getDoorState(world, x, y, z).getValue(HALF) == DoorHalf.LOWER && this.item != null) {
            drops.add(new ItemStack(this.item));
        }
        return drops;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return this.item;
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        return this.item != null ? this.item : super.getItem(world, x, y, z);
    }

    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int meta, EntityPlayer player) {
        if (!player.capabilities.isCreativeMode) return;

        if (this.getStoredDoorState(world, x, y, z).getValue(HALF) == DoorHalf.UPPER) {
            if (world.getBlock(x, y - 1, z) == this) world.setBlockToAir(x, y - 1, z);
        } else if (world.getBlock(x, y + 1, z) == this) {
            world.setBlockToAir(x, y + 1, z);
        }
    }

    @Override
    public int getFullMetadata(IBlockAccess world, int x, int y, int z) {
        // Kept only for compatibility with inherited/third-party callers.
        // No property is encoded into or decoded from legacy metadata.
        return 0;
    }

    @Override
    public boolean func_150015_f(IBlockAccess world, int x, int y, int z) {
        return this.getDoorState(world, x, y, z).getValue(OPEN);
    }

    @Override
    public int func_150013_e(IBlockAccess world, int x, int y, int z) {
        return 0;
    }

    @Override
    public BlockDoorBase setStepSound(SoundType sound) {
        super.setStepSound(sound);
        return this;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.field_150017_a = new IIcon[2];
        this.field_150016_b = new IIcon[2];
        this.field_150017_a[0] = reg.registerIcon(this.getTextureName() + "_upper");
        this.field_150016_b[0] = reg.registerIcon(this.getTextureName() + "_lower");
        this.field_150017_a[1] = new IconFlipped(this.field_150017_a[0], true, false);
        this.field_150016_b[1] = new IconFlipped(this.field_150016_b[0], true, false);
    }

    private static final class HorizontalDirectionProperty extends AbstractListedProperty<ForgeDirection> {

        private HorizontalDirectionProperty(String name) {
            super(
                name,
                ForgeDirection.class,
                List.of(ForgeDirection.NORTH, ForgeDirection.EAST, ForgeDirection.SOUTH, ForgeDirection.WEST),
                value -> value.name().toLowerCase(Locale.ROOT),
                true);
        }
    }
}
