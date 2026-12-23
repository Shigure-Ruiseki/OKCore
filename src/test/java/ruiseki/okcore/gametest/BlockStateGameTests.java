package ruiseki.okcore.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;

import io.netty.buffer.Unpooled;
import com.gtnewhorizons.horizonqa.api.TestPos;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.block.state.BSSDataManager;
import ruiseki.okcore.block.state.BlockStateCodec;
import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.BlockStateStorage;
import ruiseki.okcore.block.state.BlockStateProperties;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;
import ruiseki.okcore.core.block.BlockBlockStateTest;
import ruiseki.okcore.core.block.BlockBlockStateTestConfig;
import ruiseki.okcore.enums.EnumDye;
import ruiseki.okcore.helper.BlockStateHelpers;
import ruiseki.okcore.network.ExtendedBuffer;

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
        BlockStateContainer container = new BlockStateContainer.Builder(Blocks.stone).add(BlockStateProperties.META)
            .build();
        IBlockState base = container.getBaseState();

        helper.assertEquals(
            1,
            container.getValidStates()
                .size());
        helper.assertEquals(Integer.valueOf(0), base.getValue(BlockStateProperties.META));

        IBlockState changed = base.withProperty(BlockStateProperties.META, 7);
        helper.assertEquals(Integer.valueOf(7), changed.getValue(BlockStateProperties.META));
        helper.assertSame(base, changed.getClean());
        helper.assertEquals(
            0,
            base.getValue(BlockStateProperties.META)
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

    @GameTest(timeoutTicks = 80)
    public static void migratesLegacyChunkNbtToSavedValueTable(GameTestHelper helper) {
        BlockBlockStateTestConfig config = BlockBlockStateTestConfig._instance;
        helper.assumeTrue(
            config != null && config.getInstance() instanceof BlockBlockStateTest,
            "The OKCore blockstate test block is not registered");

        BlockBlockStateTest block = (BlockBlockStateTest) config.getInstance();
        helper.setBlock(1, 1, 1, block, 0);

        TestPos position = helper.absolute(1, 1, 1);
        Chunk chunk = helper.getWorld().getChunkFromBlockCoords(position.x(), position.z());
        int rx = position.x() & 0xF;
        int ry = position.y() & 0xF;
        int rz = position.z() & 0xF;
        ExtendedBlockStorage ebs = chunk.getBlockStorageArray()[position.y() >> 4];
        helper.assertNotNull(ebs);

        IBlockState expected = BlockStateHelpers.getBlockState(helper.getWorld(), position.x(), position.y(), position.z())
            .withProperty(BlockBlockStateTest.COLOR, EnumDye.RED)
            .withProperty(BlockBlockStateTest.FACING, ForgeDirection.EAST);

        // Construct the exact legacy "states" entry written by BSSDataManager 1.0.0.
        ExtendedBuffer legacyBuffer = new ExtendedBuffer(Unpooled.buffer());
        legacyBuffer.writeNBTTagCompound(expected.serialize());
        byte[] legacyBytes = new byte[legacyBuffer.writerIndex()];
        legacyBuffer.getBytes(0, legacyBytes);

        NBTTagCompound legacyEntry = new NBTTagCompound();
        legacyEntry.setShort("loc", BlockStateStorage.pack(rx, ry, rz));
        legacyEntry.setByteArray("data", legacyBytes);

        NBTTagList legacyStates = new NBTTagList();
        legacyStates.appendTag(legacyEntry);
        NBTTagCompound legacySection = new NBTTagCompound();
        legacySection.setTag("states", legacyStates);

        BSSDataManager manager = new BSSDataManager();
        manager.readSubChunkFromNBT(chunk, ebs, legacySection);

        BlockStateStorage migrated = BlockStateStorage.getStorage(ebs, false);
        helper.assertNotNull(migrated);
        IBlockState loaded = migrated.getBlockState(rx, ry, rz);
        helper.assertNotNull(loaded);
        helper.assertEquals(EnumDye.RED, loaded.getValue(BlockBlockStateTest.COLOR));
        helper.assertEquals(ForgeDirection.EAST, loaded.getValue(BlockBlockStateTest.FACING));

        NBTTagCompound numberedSection = new NBTTagCompound();
        manager.writeSubChunkToNBT(chunk, ebs, numberedSection);
        helper.assertTrue(numberedSection.hasKey("state_ids", 9), "Legacy state was not written as state_ids");
        helper.assertFalse(numberedSection.hasKey("states"), "Successfully migrated legacy NBT was retained");

        NBTTagList numberedStates = numberedSection.getTagList("state_ids", 10);
        helper.assertEquals(1, numberedStates.tagCount());
        int[] encodedValues = numberedStates.getCompoundTagAt(0).getIntArray("values");
        helper.assertEquals(4, encodedValues.length);

        // Re-read the newly written format to verify that the persistent IDs decode correctly.
        BlockStateStorage.removeStorage(ebs);
        manager.readSubChunkFromNBT(chunk, ebs, numberedSection);
        BlockStateStorage restored = BlockStateStorage.getStorage(ebs, false);
        helper.assertNotNull(restored);
        IBlockState roundTripped = restored.getBlockState(rx, ry, rz);
        helper.assertNotNull(roundTripped);
        helper.assertEquals(expected, roundTripped);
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
