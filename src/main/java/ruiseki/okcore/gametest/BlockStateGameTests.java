package ruiseki.okcore.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.TestPos;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.core.block.BlockBlockStateTest;
import ruiseki.okcore.core.block.BlockBlockStateTestConfig;
import ruiseki.okcore.enums.EnumDye;
import ruiseki.okcore.helper.BlockStateHelpers;

/**
 * In-game integration coverage for OKCore's native blockstate implementation.
 *
 * These tests use real Minecraft runtime classes, while keeping their fixtures isolated from
 * registered blocks so they can exercise arbitrary property combinations deterministically.
 */
@GameTestHolder("okcore")
public final class BlockStateGameTests {

    private static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final BooleanProperty MISSING = BooleanProperty.create("missing");
    private static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 2);

    @GameTest(timeoutTicks = 40)
    public static void createsEveryListedPropertyCombination(GameTestHelper helper) {
        BlockStateContainer container = createContainer();

        helper.assertEquals(
            6,
            container.getValidStates()
                .size());
        for (IBlockState state : container.getValidStates()) {
            helper.assertNotNull(state);
            helper.assertTrue(
                ACTIVE.getAllowedValues()
                    .contains(state.getValue(ACTIVE)));
            helper.assertTrue(
                LEVEL.getAllowedValues()
                    .contains(state.getValue(LEVEL)));
        }

        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void listedPropertyTransitionsUseFastMap(GameTestHelper helper) {
        BlockStateContainer container = createContainer();

        for (IBlockState state : container.getValidStates()) {
            for (Boolean active : ACTIVE.getAllowedValues()) {
                IBlockState changed = state.withProperty(ACTIVE, active);
                helper.assertEquals(active, changed.getValue(ACTIVE));
                helper.assertEquals(state.getValue(LEVEL), changed.getValue(LEVEL));
            }

            for (Integer level : LEVEL.getAllowedValues()) {
                IBlockState changed = state.withProperty(LEVEL, level);
                helper.assertEquals(state.getValue(ACTIVE), changed.getValue(ACTIVE));
                helper.assertEquals(level, changed.getValue(LEVEL));
            }

            helper.assertSame(state, state.withProperty(ACTIVE, state.getValue(ACTIVE)));
            helper.assertSame(state, state.withProperty(LEVEL, state.getValue(LEVEL)));
        }

        helper.assertTrue(
            throwsIllegalArgument(
                () -> container.getBaseState()
                    .getValue(MISSING)));
        helper.assertTrue(
            throwsIllegalArgument(
                () -> container.getBaseState()
                    .withProperty(LEVEL, 99)));
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void lazilyBuildsStableCompatibilityProperties(GameTestHelper helper) {
        IBlockState state = createContainer().getBaseState()
            .withProperty(ACTIVE, true)
            .withProperty(LEVEL, 2);

        helper.assertEquals(
            2,
            state.getPropertyKeys()
                .size());
        helper.assertTrue(
            state.getPropertyKeys()
                .contains(ACTIVE));
        helper.assertTrue(
            state.getPropertyKeys()
                .contains(LEVEL));

        Object properties = state.getProperties();
        helper.assertEquals(
            2,
            state.getProperties()
                .size());
        helper.assertSame(properties, state.getProperties());
        helper.assertEquals(
            true,
            state.getProperties()
                .get(ACTIVE));
        helper.assertEquals(
            Integer.valueOf(2),
            state.getProperties()
                .get(LEVEL));

        helper.assertTrue(throwsUnsupportedOperation(state));
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void serializesListedPropertiesByName(GameTestHelper helper) {
        BlockStateContainer container = createContainer();
        IBlockState expected = container.getBaseState()
            .withProperty(ACTIVE, true)
            .withProperty(LEVEL, 2);

        NBTTagCompound serialized = expected.serialize();
        helper.assertEquals("true", serialized.getString("active"));
        helper.assertEquals("2", serialized.getString("level"));

        IBlockState actual = container.getBaseState()
            .deserialize(serialized);
        helper.assertEquals(expected, actual);
        helper.assertEquals(expected.hashCode(), actual.hashCode());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void keepsUnlistedPropertiesOutsideListedStateIndex(GameTestHelper helper) {
        BlockStateContainer container = new BlockStateContainer.Builder(Blocks.stone).add(MetaProperty.INSTANCE)
            .build();
        IBlockState base = container.getBaseState();

        helper.assertEquals(
            1,
            container.getValidStates()
                .size());
        helper.assertEquals(Integer.valueOf(0), base.getValue(MetaProperty.INSTANCE));

        IBlockState changed = base.withProperty(MetaProperty.INSTANCE, 7);
        helper.assertEquals(Integer.valueOf(7), changed.getValue(MetaProperty.INSTANCE));
        helper.assertSame(base, changed.getClean());
        helper.assertEquals(
            0,
            base.getValue(MetaProperty.INSTANCE)
                .intValue());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void equalityIsIndependentOfFastMapInstance(GameTestHelper helper) {
        IBlockState left = createContainer().getBaseState()
            .withProperty(ACTIVE, true)
            .withProperty(LEVEL, 2);
        IBlockState right = createContainer().getBaseState()
            .withProperty(ACTIVE, true)
            .withProperty(LEVEL, 2);

        helper.assertNotSame(left, right);
        helper.assertEquals(left, right);
        helper.assertEquals(left.hashCode(), right.hashCode());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 80)
    public static void storesAndReadsNativeStateInWorldChunk(GameTestHelper helper) {
        BlockBlockStateTestConfig config = BlockBlockStateTestConfig._instance;
        helper.assumeTrue(
            config != null && config.getInstance() instanceof BlockBlockStateTest,
            "The OKCore blockstate test block is not registered");

        BlockBlockStateTest block = (BlockBlockStateTest) config.getInstance();
        TestPos position = helper.absolute(1, 1, 1);
        helper.setBlock(1, 1, 1, block, 0);

        IBlockState placed = BlockStateHelpers
            .getBlockState(helper.getWorld(), position.x(), position.y(), position.z());
        IBlockState expected = placed.withProperty(BlockBlockStateTest.COLOR, EnumDye.RED)
            .withProperty(BlockBlockStateTest.FACING, ForgeDirection.EAST);

        helper.assertTrue(
            BlockStateHelpers.setBlockState(helper.getWorld(), position.x(), position.y(), position.z(), expected, 3),
            "Could not store the native blockstate in the chunk");

        IBlockState actual = BlockStateHelpers
            .getBlockState(helper.getWorld(), position.x(), position.y(), position.z());
        helper.assertEquals(EnumDye.RED, actual.getValue(BlockBlockStateTest.COLOR));
        helper.assertEquals(ForgeDirection.EAST, actual.getValue(BlockBlockStateTest.FACING));
        helper.assertBlockPresent(block, 1, 1, 1);
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void rejectsInvalidPropertyNames(GameTestHelper helper) {
        BooleanProperty invalidName = BooleanProperty.create("not-valid");

        helper.assertTrue(
            throwsIllegalArgument(
                () -> new BlockStateContainer.Builder(Blocks.stone).add(invalidName)
                    .build()));
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void storesDoorHalvesWithVanillaPropertyOwnership(GameTestHelper helper) {
        ruiseki.okcore.block.BlockDoorBase door = new ruiseki.okcore.block.BlockDoorBase(
            net.minecraft.block.material.Material.wood);

        helper.setBlock(2, 0, 2, Blocks.stone, 0);
        helper.setBlock(2, 1, 2, door, 0);
        helper.setBlock(2, 2, 2, door, 0);

        door.placeDoor(helper.getWorld(), 2, 1, 2, ForgeDirection.EAST, true);

        IBlockState lower = BlockStateHelpers.getBlockState(helper.getWorld(), 2, 1, 2);
        IBlockState upper = BlockStateHelpers.getBlockState(helper.getWorld(), 2, 2, 2);

        helper.assertEquals(ruiseki.okcore.block.BlockDoorBase.DoorHalf.LOWER, lower.getValue(
            ruiseki.okcore.block.BlockDoorBase.HALF));
        helper.assertEquals(ForgeDirection.EAST, lower.getValue(ruiseki.okcore.block.BlockDoorBase.FACING));
        helper.assertEquals(false, lower.getValue(ruiseki.okcore.block.BlockDoorBase.OPEN));
        helper.assertEquals(
            ruiseki.okcore.block.BlockDoorBase.DoorHinge.LEFT,
            lower.getValue(ruiseki.okcore.block.BlockDoorBase.HINGE));

        helper.assertEquals(ruiseki.okcore.block.BlockDoorBase.DoorHalf.UPPER, upper.getValue(
            ruiseki.okcore.block.BlockDoorBase.HALF));
        helper.assertEquals(
            ruiseki.okcore.block.BlockDoorBase.DoorHinge.RIGHT,
            upper.getValue(ruiseki.okcore.block.BlockDoorBase.HINGE));
        helper.assertEquals(false, upper.getValue(ruiseki.okcore.block.BlockDoorBase.POWERED));
        helper.assertEquals(ForgeDirection.NORTH, upper.getValue(ruiseki.okcore.block.BlockDoorBase.FACING));

        helper.assertEquals(
            ruiseki.okcore.block.BlockDoorBase.DoorHinge.RIGHT,
            door.getDoorState(helper.getWorld(), 2, 1, 2).getValue(ruiseki.okcore.block.BlockDoorBase.HINGE));
        helper.assertEquals(
            ForgeDirection.EAST,
            door.getDoorState(helper.getWorld(), 2, 2, 2).getValue(ruiseki.okcore.block.BlockDoorBase.FACING));
        helper.succeed();
    }

    private static BlockStateContainer createContainer() {
        return new BlockStateContainer.Builder(Blocks.stone).add(ACTIVE)
            .add(LEVEL)
            .build();
    }

    private static boolean throwsIllegalArgument(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static boolean throwsUnsupportedOperation(IBlockState state) {
        try {
            state.getPropertyKeys()
                .clear();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }
}
