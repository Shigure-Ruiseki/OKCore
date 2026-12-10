package ruiseki.okcore.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;

/**
 * In-game integration coverage for OKCore's native blockstate implementation.
 *
 * These tests use real Minecraft runtime classes, while keeping their fixtures isolated from
 * registered blocks so they can exercise arbitrary property combinations deterministically.
 */
@GameTestHolder("okcore")
public final class BlockStateGameTests {

    private static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final BooleanProperty POWERED = BooleanProperty.create("powered");
    private static final BooleanProperty MISSING = BooleanProperty.create("missing");
    private static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 2);

    @GameTest(timeoutTicks = 40)
    public static void createsEveryListedPropertyCombination(GameTestHelper helper) {
        BlockStateContainer container = createContainer();

        helper.assertEquals(6, container.getValidStates().size());
        for (IBlockState state : container.getValidStates()) {
            helper.assertNotNull(state);
            helper.assertTrue(ACTIVE.getAllowedValues().contains(state.getValue(ACTIVE)));
            helper.assertTrue(LEVEL.getAllowedValues().contains(state.getValue(LEVEL)));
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

        helper.assertTrue(throwsIllegalArgument(() -> container.getBaseState().getValue(MISSING)));
        helper.assertTrue(throwsIllegalArgument(() -> container.getBaseState().withProperty(LEVEL, 99)));
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void lazilyBuildsStableCompatibilityProperties(GameTestHelper helper) {
        IBlockState state = createContainer().getBaseState()
            .withProperty(ACTIVE, true)
            .withProperty(LEVEL, 2);

        helper.assertEquals(2, state.getPropertyKeys().size());
        helper.assertTrue(state.getPropertyKeys().contains(ACTIVE));
        helper.assertTrue(state.getPropertyKeys().contains(LEVEL));

        Object properties = state.getProperties();
        helper.assertEquals(2, state.getProperties().size());
        helper.assertSame(properties, state.getProperties());
        helper.assertEquals(Boolean.TRUE, state.getProperties().get(ACTIVE));
        helper.assertEquals(Integer.valueOf(2), state.getProperties().get(LEVEL));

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

        IBlockState actual = container.getBaseState().deserialize(serialized);
        helper.assertEquals(expected, actual);
        helper.assertEquals(expected.hashCode(), actual.hashCode());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void keepsUnlistedPropertiesOutsideListedStateIndex(GameTestHelper helper) {
        BlockStateContainer container = new BlockStateContainer.Builder(Blocks.stone)
            .add(MetaProperty.INSTANCE)
            .build();
        IBlockState base = container.getBaseState();

        helper.assertEquals(1, container.getValidStates().size());
        helper.assertEquals(Integer.valueOf(0), base.getValue(MetaProperty.INSTANCE));

        IBlockState changed = base.withProperty(MetaProperty.INSTANCE, 7);
        helper.assertEquals(Integer.valueOf(7), changed.getValue(MetaProperty.INSTANCE));
        helper.assertSame(base, changed.getClean());
        helper.assertEquals(0, base.getValue(MetaProperty.INSTANCE).intValue());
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

    @GameTest(timeoutTicks = 40)
    public static void rejectsInvalidPropertyNames(GameTestHelper helper) {
        BooleanProperty invalidName = BooleanProperty.create("not-valid");

        helper.assertTrue(
            throwsIllegalArgument(
                () -> new BlockStateContainer.Builder(Blocks.stone).add(invalidName).build()));
        helper.succeed();
    }

    private static BlockStateContainer createContainer() {
        return new BlockStateContainer.Builder(Blocks.stone)
            .add(ACTIVE)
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
            state.getPropertyKeys().clear();
            return false;
        } catch (UnsupportedOperationException expected) {
            return true;
        }
    }
}
