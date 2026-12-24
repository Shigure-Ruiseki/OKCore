package ruiseki.okcore.block.state;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import cpw.mods.fml.common.Mod;
import ruiseki.okcore.OKCore;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.EnumProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;
import ruiseki.okcore.block.state.property.listed.StringProperty;
import ruiseki.okcore.block.state.property.unlisted.MetaProperty;
import ruiseki.okcore.datastructure.fastmap.FastMap;
import ruiseki.okcore.enums.EnumDye;

@Mod(modid = "okcoregametests", name = "OKCore GameTests", version = "1.0")
@GameTestHolder("okcore")
public final class FastMapGameTests {

    private static final BooleanProperty ENABLED = BooleanProperty.create("enabled");
    private static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 2);
    private static final List<IListedProperty<?>> PROPERTIES = List.of(ENABLED, LEVEL);
    private static final ImmutableMap<IUnlistedProperty<?>, Optional<?>> NO_UNLISTED_PROPERTIES = ImmutableMap.of();
    // Volatile benchmark sink: writes prevent the measured operations from being eliminated.
    @SuppressWarnings("UnusedVariable")
    private static volatile Object blackhole;

    @GameTest(timeoutTicks = 40)
    public static void indexedValuesAndNeighbors(GameTestHelper helper) {
        Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states = createStates(PROPERTIES);
        FastMap<BlockState> fastMap = new FastMap<>(PROPERTIES, orderedStates(states), false);
        for (Map.Entry<Map<IListedProperty<?>, Comparable<?>>, BlockState> entry : states.entrySet()) {
            int index = fastMap.getIndexOf(entry.getKey());
            for (IListedProperty<?> property : PROPERTIES) {
                helper.assertEquals(
                    entry.getKey()
                        .get(property),
                    fastMap.getValue(index, property));
            }
        }

        Map<IListedProperty<?>, Comparable<?>> base = states.entrySet()
            .iterator()
            .next()
            .getKey();
        int baseIndex = fastMap.getIndexOf(base);
        Map<IListedProperty<?>, Comparable<?>> neighbor = new LinkedHashMap<>(base);
        neighbor.put(ENABLED, true);
        helper.assertEquals(findState(states, neighbor), fastMap.with(baseIndex, ENABLED, true));
        helper.assertNull(fastMap.with(baseIndex, LEVEL, 99));
        helper.assertNull(fastMap.getValue(baseIndex, BooleanProperty.create("missing")));
        helper.assertEquals(2, fastMap.numProperties());

        SavedValueTable storage = new SavedValueTable(OKCore._instance);
        Map<String, List<String>> valuesByProperty = new LinkedHashMap<>();
        valuesByProperty.put("facing", List.of("north", "south", "east", "west"));
        valuesByProperty.put("powered", List.of("false", "true"));
        storage.merge("okcore:test_block", valuesByProperty);

        NBTTagCompound serialized = new NBTTagCompound();
        storage.writeToNBT(serialized);

        SavedValueTable restored = new SavedValueTable(OKCore._instance);
        restored.readFromNBT(serialized);
        List<SavedValueTable.TableProperty> properties = restored.getProperties("okcore:test_block");
        helper.assertEquals(2, properties.size());
        helper.assertEquals(
            "facing",
            properties.get(0)
                .getName());
        helper.assertEquals(
            List.of("north", "south", "east", "west"),
            properties.get(0)
                .getValueNames());
        helper.assertEquals(
            "powered",
            properties.get(1)
                .getName());
        helper.assertEquals(
            List.of("false", "true"),
            properties.get(1)
                .getValueNames());

        NBTTagCompound legacy = new NBTTagCompound();
        NBTTagList legacyBlocks = new NBTTagList();
        NBTTagCompound legacyBlock = new NBTTagCompound();
        legacyBlock.setString("id", "okcore:legacy_block");
        NBTTagList legacyProperties = new NBTTagList();
        NBTTagCompound legacyProperty = new NBTTagCompound();
        legacyProperty.setString("name", "axis");
        NBTTagList legacyValues = new NBTTagList();
        legacyValues.appendTag(new NBTTagString("x"));
        legacyValues.appendTag(new NBTTagString("y"));
        legacyProperty.setTag("values", legacyValues);
        legacyProperties.appendTag(legacyProperty);
        legacyBlock.setTag("properties", legacyProperties);
        legacyBlocks.appendTag(legacyBlock);
        legacy.setTag("blocks", legacyBlocks);

        SavedValueTable migrated = new SavedValueTable(OKCore._instance);
        migrated.readFromNBT(legacy);
        List<SavedValueTable.TableProperty> migratedProperties = migrated.getProperties("okcore:legacy_block");
        helper.assertEquals(1, migratedProperties.size());
        helper.assertEquals(
            "axis",
            migratedProperties.get(0)
                .getName());
        helper.assertEquals(
            List.of("x", "y"),
            migratedProperties.get(0)
                .getValueNames());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void compactAndBinaryMatchForEveryState(GameTestHelper helper) {
        Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states = createStates(PROPERTIES);
        List<BlockState> orderedStates = orderedStates(states);
        FastMap<BlockState> compact = new FastMap<>(PROPERTIES, orderedStates, true);
        FastMap<BlockState> binary = new FastMap<>(PROPERTIES, orderedStates, false);
        for (Map.Entry<Map<IListedProperty<?>, Comparable<?>>, BlockState> entry : states.entrySet()) {
            int compactIndex = compact.getIndexOf(entry.getKey());
            int binaryIndex = binary.getIndexOf(entry.getKey());
            Map<IListedProperty<?>, Comparable<?>> neighbor = new LinkedHashMap<>(entry.getKey());
            neighbor.put(ENABLED, false);
            helper.assertEquals(findState(states, neighbor), compact.with(compactIndex, ENABLED, false));
            helper.assertEquals(findState(states, neighbor), binary.with(binaryIndex, ENABLED, false));
            helper.assertEquals(compact.getValue(compactIndex, LEVEL), binary.getValue(binaryIndex, LEVEL));
        }
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void restoresCanonicalStatesFromMatrixIndexes(GameTestHelper helper) {
        Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states = createStates(PROPERTIES);
        List<BlockState> orderedStates = orderedStates(states);
        FastMap<BlockState> fastMap = new FastMap<>(PROPERTIES, orderedStates, false);

        for (int i = 0; i < orderedStates.size(); i++) {
            orderedStates.get(i)
                .initializeFastMap(fastMap, fastMap.getInputStateIndex(i));
        }

        for (BlockState source : orderedStates) {
            for (int targetIndex = 0; targetIndex < orderedStates.size(); targetIndex++) {
                BlockState target = orderedStates.get(targetIndex);
                int targetMapIndex = fastMap.getInputStateIndex(targetIndex);
                helper.assertSame(target, source.withSavedValueMapIndex(targetMapIndex));
            }
        }
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void restoresListedValuesWithoutDroppingUnlistedProperties(GameTestHelper helper) {
        BlockStateContainer container = new BlockStateContainer.Builder(Blocks.stone).add(ENABLED)
            .add(LEVEL)
            .add(MetaProperty.INSTANCE)
            .build();
        BlockState base = (BlockState) container.getBaseState();
        BlockState changed = (BlockState) base.withProperty(ENABLED, true)
            .withProperty(MetaProperty.INSTANCE, 7);
        BlockState cleanState = (BlockState) changed.getClean();

        BlockState restored = (BlockState) changed.withSavedValueMapIndex(base.getFastMapIndex());

        helper.assertEquals(base.getValue(ENABLED), restored.getValue(ENABLED));
        helper.assertEquals(base.getValue(LEVEL), restored.getValue(LEVEL));
        helper.assertEquals(Integer.valueOf(7), restored.getValue(MetaProperty.INSTANCE));
        helper.assertSame(cleanState, restored.getClean());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void specializedAndGenericPropertyIndexers(GameTestHelper helper) {
        EnumProperty<EnumDye> dye = EnumProperty.create("dye", EnumDye.class);
        StringProperty string = StringProperty.create("string", List.of("first", "second", "third"));
        List<IListedProperty<?>> properties = List.of(dye, string);
        Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states = createStates(properties);
        FastMap<BlockState> fastMap = new FastMap<>(properties, orderedStates(states), false);
        for (Map.Entry<Map<IListedProperty<?>, Comparable<?>>, BlockState> entry : states.entrySet()) {
            int index = fastMap.getIndexOf(entry.getKey());
            helper.assertEquals(
                entry.getKey()
                    .get(dye),
                fastMap.getValue(index, dye));
            helper.assertEquals(
                entry.getKey()
                    .get(string),
                fastMap.getValue(index, string));
        }
        helper.succeed();
    }

    @GameTest(timeoutTicks = 1200)
    public static void benchmarkFastMapStrategies(GameTestHelper helper) {
        String enabled = System.getenv("OKCORE_GAME_BENCHMARKS_ENABLED");
        if (!"true".equalsIgnoreCase(enabled) && !Boolean.getBoolean("OKCORE_GAME_BENCHMARKS_ENABLED")) {
            helper.assumeTrue(false, "Set OKCORE_GAME_BENCHMARKS_ENABLED=true to run FastMap benchmarks");
        }

        List<Case> cases = List.of(
            new Case("boolean_integer_3", PROPERTIES),
            new Case(
                "boolean_boolean_integer_5",
                List.of(
                    BooleanProperty.create("first"),
                    BooleanProperty.create("second"),
                    IntegerProperty.create("level", 0, 4))));
        List<String> rows = new ArrayList<>();
        rows.add("scenario,layout,property_count,state_count,build_ns,get_value_ns,with_ns,build_alloc_bytes");
        for (int caseIndex = 0; caseIndex < cases.size(); caseIndex++) {
            Case scenario = cases.get(caseIndex);
            Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states = createStates(scenario.properties);
            List<BlockState> orderedStates = orderedStates(states);
            List<Boolean> layouts = caseIndex == 0 ? List.of(true, false) : List.of(false, true);
            for (boolean compact : layouts) {
                FastMap<BlockState> fastMap = new FastMap<>(scenario.properties, orderedStates, compact);
                int stateIndex = fastMap.getInputStateIndex(0);
                IListedProperty<?> target = scenario.properties.get(0);
                Comparable<?> nextValue = secondValue(target);
                rows.add(
                    String.format(
                        Locale.ROOT,
                        "%s,%s,%d,%d,%.3f,%.3f,%.3f,%.3f",
                        scenario.name,
                        compact ? "COMPACT" : "BINARY",
                        scenario.properties.size(),
                        orderedStates.size(),
                        medianBuildNs(scenario.properties, orderedStates, compact),
                        medianGetNs(fastMap, stateIndex, target),
                        medianWithNs(fastMap, stateIndex, target, nextValue),
                        medianBuildAllocatedBytes(scenario.properties, orderedStates, compact)));
            }
        }
        writeResults(rows);
        helper.succeed();
    }

    private static Comparable<?> secondValue(IListedProperty<?> property) {
        java.util.Iterator<?> values = property.getAllowedValues()
            .iterator();
        values.next();
        return (Comparable<?>) values.next();
    }

    private static Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> createStates(
        List<IListedProperty<?>> properties) {
        Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states = new LinkedHashMap<>();
        addStates(properties, 0, new LinkedHashMap<>(), states);
        return states;
    }

    private static BlockState findState(Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states,
        Map<IListedProperty<?>, Comparable<?>> propertyValues) {
        for (Map.Entry<Map<IListedProperty<?>, Comparable<?>>, BlockState> entry : states.entrySet()) {
            if (entry.getKey()
                .equals(propertyValues)) return entry.getValue();
        }
        return null;
    }

    private static List<BlockState> orderedStates(Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states) {
        List<BlockState> result = new ArrayList<>(states.size());
        for (Map.Entry<Map<IListedProperty<?>, Comparable<?>>, BlockState> entry : states.entrySet()) {
            result.add(entry.getValue());
        }
        return result;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static void addStates(List<IListedProperty<?>> properties, int propertyIndex,
        Map<IListedProperty<?>, Comparable<?>> values, Map<Map<IListedProperty<?>, Comparable<?>>, BlockState> states) {
        if (propertyIndex == properties.size()) {
            ImmutableMap<IListedProperty<?>, Comparable<?>> propertyValues = ImmutableMap.copyOf(values);
            states.put(propertyValues, new BlockState(null, propertyValues, NO_UNLISTED_PROPERTIES));
            return;
        }
        IListedProperty property = properties.get(propertyIndex);
        for (Object value : property.getAllowedValues()) {
            values.put(property, (Comparable<?>) value);
            addStates(properties, propertyIndex + 1, values, states);
        }
        values.remove(property);
    }

    private static double medianBuildNs(List<IListedProperty<?>> properties, List<BlockState> states, boolean compact) {
        for (int i = 0; i < 10; i++) blackhole = new FastMap<>(properties, states, compact);
        long[] samples = new long[5];
        for (int round = 0; round < samples.length; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < 8; i++) blackhole = new FastMap<>(properties, states, compact);
            samples[round] = (System.nanoTime() - start) / 8;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static double medianBuildAllocatedBytes(List<IListedProperty<?>> properties, List<BlockState> states,
        boolean compact) {
        Method method = allocationMethod();
        if (method == null) return -1;
        Object bean = ManagementFactory.getThreadMXBean();
        double[] samples = new double[5];
        for (int round = 0; round < samples.length; round++) {
            long before = allocatedBytes(bean, method);
            for (int i = 0; i < 8; i++) blackhole = new FastMap<>(properties, states, compact);
            long after = allocatedBytes(bean, method);
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / 8.0;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static double medianGetNs(FastMap<BlockState> fastMap, int stateIndex, IListedProperty<?> property) {
        for (int i = 0; i < 20_000; i++) blackhole = fastMap.getValue(stateIndex, property);
        long[] samples = new long[5];
        for (int round = 0; round < samples.length; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < 50_000; i++) blackhole = fastMap.getValue(stateIndex, property);
            samples[round] = (System.nanoTime() - start) / 50_000;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static double medianWithNs(FastMap<BlockState> fastMap, int stateIndex, IListedProperty<?> property,
        Comparable<?> nextValue) {
        for (int i = 0; i < 20_000; i++) blackhole = fastMap.withUnsafe(stateIndex, property, nextValue);
        long[] samples = new long[5];
        for (int round = 0; round < samples.length; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < 50_000; i++) blackhole = fastMap.withUnsafe(stateIndex, property, nextValue);
            samples[round] = (System.nanoTime() - start) / 50_000;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static Method allocationMethod() {
        try {
            Class<?> beanType = Class.forName("com.sun.management.ThreadMXBean");
            Object bean = ManagementFactory.getThreadMXBean();
            if (!beanType.isInstance(bean) || !((Boolean) beanType.getMethod("isThreadAllocatedMemorySupported")
                .invoke(bean))) return null;
            if (!((Boolean) beanType.getMethod("isThreadAllocatedMemoryEnabled")
                .invoke(bean))) {
                beanType.getMethod("setThreadAllocatedMemoryEnabled", boolean.class)
                    .invoke(bean, true);
            }
            return beanType.getMethod("getThreadAllocatedBytes", long.class);
        } catch (ReflectiveOperationException | SecurityException ignored) {
            return null;
        }
    }

    private static long allocatedBytes(Object bean, Method method) {
        try {
            return ((Long) method.invoke(
                bean,
                Thread.currentThread()
                    .getId())).longValue();
        } catch (ReflectiveOperationException ignored) {
            return -1;
        }
    }

    private static void writeResults(List<String> rows) {
        try {
            java.nio.file.Path file = java.nio.file.Paths.get("logs", "okcore-fastmap-strategy-game-benchmarks.csv");
            java.nio.file.Files.createDirectories(file.getParent());
            try (java.io.BufferedWriter writer = java.nio.file.Files.newBufferedWriter(
                file,
                java.nio.charset.StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                java.nio.file.StandardOpenOption.WRITE)) {
                for (String row : rows) {
                    writer.write(row);
                    writer.newLine();
                }
            }
        } catch (java.io.IOException e) {
            throw new RuntimeException("Could not write FastMap benchmark results", e);
        }
    }

    private static final class Case {

        private final String name;
        private final List<IListedProperty<?>> properties;

        private Case(String name, List<IListedProperty<?>> properties) {
            this.name = name;
            this.properties = properties;
        }
    }
}
