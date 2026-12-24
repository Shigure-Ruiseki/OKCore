package ruiseki.okcore.gametest;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.BlockStateStorage;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.SavedValueNumbers;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;
import ruiseki.okcore.core.block.BlockBlockStateTest;
import ruiseki.okcore.core.block.BlockBlockStateTestConfig;
import ruiseki.okcore.enums.EnumDye;

/**
 * Opt-in in-game microbenchmarks for native blockstate containers.
 *
 * Horizon-QA executes the benchmark on the Minecraft server thread with the actual mod runtime and
 * classpath.
 */
@GameTestHolder("okcore")
public final class BlockStatePerformanceGameTests {

    private static final int BUILD_WARMUP_ITERATIONS = 2;
    private static final int BUILD_ITERATIONS = 8;
    private static final int OPERATION_WARMUP_ITERATIONS = 2_000;
    private static final int OPERATION_ITERATIONS = 10_000;
    private static final int ROUNDS = 3;
    private static final String RESULTS_FILE = "okcore-blockstate-game-benchmarks.csv";
    private static final int[] STORAGE_ENTRY_COUNTS = { 16, 64, 256, 1024, 4096 };
    private static final int STORAGE_WARMUP_ITERATIONS = 5_000;
    private static final int STORAGE_MEASURE_ITERATIONS = 50_000;
    private static final int STORAGE_ROUNDS = 5;
    private static final int STORAGE_ITERATION_VISITS = 100_000;
    private static final String STORAGE_RESULTS_FILE = "okcore-blockstate-storage-game-benchmarks.csv";
    private static final int NUMBERING_WARMUP_ITERATIONS = 5_000;
    private static final int NUMBERING_MEASURE_ITERATIONS = 50_000;
    private static final int NUMBERING_ROUNDS = 5;
    private static final String NUMBERING_RESULTS_FILE = "okcore-blockstate-numbering-game-benchmarks.csv";
    private static final Object ALLOCATION_BEAN = allocationBean();
    private static final Method THREAD_ALLOCATED_BYTES = allocationMethod();

    @SuppressWarnings("UnusedVariable") // Volatile writes keep benchmark results observable to the JVM.
    private static volatile Object blackhole;

    /**
     * This benchmark is skipped during ordinary GameTest runs. CI opts in explicitly using
     * OKCORE_GAME_BENCHMARKS_ENABLED=true.
     */
    @GameTest(timeoutTicks = 1200)
    public static void benchmarkBlockStateScenarios(GameTestHelper helper) {
        helper.assumeTrue(isEnabled(), "Set OKCORE_GAME_BENCHMARKS_ENABLED=true to run blockstate benchmarks");

        List<Scenario> scenarios = new ArrayList<>();
        scenarios.add(booleanScenario(2));
        scenarios.add(booleanScenario(4));
        scenarios.add(booleanScenario(6));
        scenarios.add(booleanScenario(8));
        scenarios.add(integerScenario(2));
        scenarios.add(integerScenario(5));
        scenarios.add(integerScenario(7));
        scenarios.add(integerScenario(8));
        scenarios.add(integerScenario(16));
        scenarios.add(integerScenario(32));
        scenarios.add(mixedRadixScenario());

        List<String> rows = new ArrayList<>();
        rows.add(
            "scenario,property_count,state_count,build_ns,get_value_ns,with_property_ns,build_alloc_bytes,get_value_alloc_bytes,with_property_alloc_bytes");

        for (Scenario scenario : scenarios) {
            BlockStateContainer container = createContainer(scenario.properties);
            IBlockState initialState = container.getBaseState();

            double buildNs = medianBuildNs(scenario);
            double getValueNs = medianGetValueNs(initialState, scenario.targetProperty);
            double withPropertyNs = medianWithPropertyNs(initialState, scenario.targetProperty, scenario.values);
            double buildAllocBytes = medianBuildAllocatedBytes(scenario);
            double getValueAllocBytes = medianGetValueAllocatedBytes(initialState, scenario.targetProperty);
            double withPropertyAllocBytes = medianWithPropertyAllocatedBytes(
                initialState,
                scenario.targetProperty,
                scenario.values);

            rows.add(
                String.format(
                    Locale.ROOT,
                    "%s,%d,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f",
                    scenario.name,
                    scenario.properties.length,
                    container.getValidStates()
                        .size(),
                    buildNs,
                    getValueNs,
                    withPropertyNs,
                    buildAllocBytes,
                    getValueAllocBytes,
                    withPropertyAllocBytes));

            System.out.println("[OKCore blockstate benchmark] " + rows.get(rows.size() - 1));
        }

        writeResults(rows);
        helper.succeed();
    }

    /**
     * Benchmarks the sparse per-section storage used by native blockstates.
     *
     * The fixture uses real registered OKCore blockstates, while prebuilding keys and values outside
     * measured regions. This isolates BlockStateStorage's operations from world mutation and block
     * update notifications; the separate correctness GameTests cover the chunk integration path.
     */
    @GameTest(timeoutTicks = 1200)
    public static void benchmarkBlockStateStorage(GameTestHelper helper) {
        helper.assumeTrue(isEnabled(), "Set OKCORE_GAME_BENCHMARKS_ENABLED=true to run blockstate benchmarks");

        BlockBlockStateTestConfig config = BlockBlockStateTestConfig._instance;
        helper.assumeTrue(
            config != null && config.getInstance() instanceof BlockBlockStateTest,
            "The OKCore blockstate test block is not registered");

        BlockBlockStateTest block = (BlockBlockStateTest) config.getInstance();
        List<String> rows = new ArrayList<>();
        rows.add(
            "entries,sequential_get_ns,permuted_get_ns,has_state_ns,set_state_ns,for_each_ns_per_entry,copy_ns_per_entry");

        for (int entryCount : STORAGE_ENTRY_COUNTS) {
            StorageFixture fixture = createStorageFixture(block, entryCount);
            helper.assertEquals(entryCount, fixture.storage.size());

            double sequentialGetNs = medianStorageGetNs(fixture, false);
            double permutedGetNs = medianStorageGetNs(fixture, true);
            double hasStateNs = medianStorageHasStateNs(fixture);
            double setStateNs = medianStorageSetStateNs(fixture);
            double forEachNs = medianStorageForEachNsPerEntry(fixture);
            double copyNs = medianStorageCopyNsPerEntry(fixture);

            rows.add(
                String.format(
                    Locale.ROOT,
                    "%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f",
                    entryCount,
                    sequentialGetNs,
                    permutedGetNs,
                    hasStateNs,
                    setStateNs,
                    forEachNs,
                    copyNs));
            System.out.println("[OKCore blockstate storage benchmark] " + rows.get(rows.size() - 1));
        }

        writeStorageResults(rows);
        helper.succeed();
    }

    @GameTest(timeoutTicks = 1200)
    public static void decodesStableNumbersDirectlyIntoCanonicalStates(GameTestHelper helper) {
        BlockBlockStateTestConfig config = BlockBlockStateTestConfig._instance;
        helper.assumeTrue(
            config != null && config.getInstance() instanceof BlockBlockStateTest,
            "The OKCore blockstate test block is not registered");

        BlockBlockStateTest block = (BlockBlockStateTest) config.getInstance();
        IBlockState defaultState = block.okcore$getDefaultState();
        for (EnumDye color : EnumDye.values()) {
            for (ForgeDirection facing : ForgeDirection.VALID_DIRECTIONS) {
                IBlockState expected = defaultState.withProperty(BlockBlockStateTest.COLOR, color)
                    .withProperty(BlockBlockStateTest.FACING, facing);
                int[] numbers = SavedValueNumbers.numberSavedValues(expected);
                helper.assertEquals(expected, SavedValueNumbers.readSavedValues(defaultState, numbers));
            }
        }

        helper.assertSame(defaultState, SavedValueNumbers.readSavedValues(defaultState, new int[] { -1, -1 }));
        helper.assertSame(
            defaultState,
            SavedValueNumbers.readSavedValues(defaultState, new int[] { Integer.MAX_VALUE, -1 }));
        helper.succeed();
    }

    /**
     * Compares the stable numeric chunk numbering with the previous string-valued NBT representation.
     *
     * The test uses a registered native block so the SavedValueTable is the real world-scoped table
     * loaded by HorizonQA, rather than a synthetic numbering fixture.
     */
    @GameTest(timeoutTicks = 1200)
    public static void benchmarkBlockStateNumbering(GameTestHelper helper) {
        helper.assumeTrue(isEnabled(), "Set OKCORE_GAME_BENCHMARKS_ENABLED=true to run blockstate benchmarks");

        BlockBlockStateTestConfig config = BlockBlockStateTestConfig._instance;
        helper.assumeTrue(
            config != null && config.getInstance() instanceof BlockBlockStateTest,
            "The OKCore blockstate test block is not registered");

        BlockBlockStateTest block = (BlockBlockStateTest) config.getInstance();
        IBlockState initialState = block.okcore$getDefaultState();
        IBlockState state = initialState.withProperty(BlockBlockStateTest.COLOR, EnumDye.RED)
            .withProperty(BlockBlockStateTest.FACING, ForgeDirection.EAST);

        int[] savedNumbers = SavedValueNumbers.numberSavedValues(state);
        NBTTagCompound legacyNbt = state.serialize();
        helper.assertEquals(state, SavedValueNumbers.readSavedValues(initialState, savedNumbers));
        helper.assertEquals(state, initialState.deserialize(legacyNbt));

        List<String> rows = new ArrayList<>();
        rows.add(
            "property_count,encoded_value_count,encode_persistent_ns,decode_persistent_ns,serialize_nbt_ns,deserialize_nbt_ns,encode_persistent_alloc_bytes,decode_persistent_alloc_bytes,serialize_nbt_alloc_bytes,deserialize_nbt_alloc_bytes");
        double encodeNs = medianNumberingEncodeNs(state);
        double decodeNs = medianNumberingDecodeNs(initialState, savedNumbers);
        double serializeNs = medianNumberingSerializeNbtNs(state);
        double deserializeNs = medianNumberingDeserializeNbtNs(initialState, legacyNbt);
        double encodeAllocBytes = medianNumberingEncodeAllocatedBytes(state);
        double decodeAllocBytes = medianNumberingDecodeAllocatedBytes(initialState, savedNumbers);
        double serializeAllocBytes = medianNumberingSerializeNbtAllocatedBytes(state);
        double deserializeAllocBytes = medianNumberingDeserializeNbtAllocatedBytes(initialState, legacyNbt);
        rows.add(
            String.format(
                Locale.ROOT,
                "%d,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f",
                block.okcore$getStateContainer()
                    .getProperties()
                    .size(),
                savedNumbers.length,
                encodeNs,
                decodeNs,
                serializeNs,
                deserializeNs,
                encodeAllocBytes,
                decodeAllocBytes,
                serializeAllocBytes,
                deserializeAllocBytes));

        System.out.println("[OKCore blockstate numbering benchmark] " + rows.get(1));
        writeNumberingResults(rows);
        helper.succeed();
    }

    private static boolean isEnabled() {
        String environment = System.getenv("OKCORE_GAME_BENCHMARKS_ENABLED");
        if ("true".equalsIgnoreCase(environment)) return true;
        return Boolean.getBoolean("OKCORE_GAME_BENCHMARKS_ENABLED");
    }

    private static Scenario booleanScenario(int propertyCount) {
        IListedProperty<?>[] properties = new IListedProperty<?>[propertyCount];
        for (int i = 0; i < propertyCount; i++) {
            properties[i] = BooleanProperty.create("property_" + i);
        }

        return new Scenario("boolean_" + propertyCount, properties, properties[0], new Comparable<?>[] { false, true });
    }

    private static Scenario integerScenario(int cardinality) {
        IntegerProperty property = IntegerProperty.create("value", 0, cardinality - 1);
        return new Scenario(
            "integer_" + cardinality,
            new IListedProperty<?>[] { property },
            property,
            integerValues(cardinality));
    }

    private static Scenario mixedRadixScenario() {
        BooleanProperty first = BooleanProperty.create("first");
        BooleanProperty second = BooleanProperty.create("second");
        IntegerProperty level = IntegerProperty.create("level", 0, 4);
        return new Scenario(
            "mixed_boolean_boolean_integer_5",
            new IListedProperty<?>[] { first, second, level },
            level,
            integerValues(5));
    }

    private static Comparable<?>[] integerValues(int cardinality) {
        Comparable<?>[] values = new Comparable<?>[cardinality];
        for (int i = 0; i < cardinality; i++) values[i] = Integer.valueOf(i);
        return values;
    }

    private static BlockStateContainer createContainer(IListedProperty<?>[] properties) {
        // Use the direct constructor so the measurement excludes Builder and Forge event-bus overhead.
        return new BlockStateContainer(Blocks.stone, properties, new IUnlistedProperty<?>[0]);
    }

    private static double medianBuildNs(Scenario scenario) {
        for (int i = 0; i < BUILD_WARMUP_ITERATIONS; i++) {
            blackhole = createContainer(scenario.properties);
        }

        long[] samples = new long[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < BUILD_ITERATIONS; i++) {
                blackhole = createContainer(scenario.properties);
            }
            samples[round] = (System.nanoTime() - start) / BUILD_ITERATIONS;
        }
        return median(samples);
    }

    private static double medianBuildAllocatedBytes(Scenario scenario) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        for (int i = 0; i < BUILD_WARMUP_ITERATIONS; i++) blackhole = createContainer(scenario.properties);

        double[] samples = new double[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < BUILD_ITERATIONS; i++) blackhole = createContainer(scenario.properties);
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) BUILD_ITERATIONS;
        }
        return median(samples);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static double medianGetValueNs(IBlockState state, IListedProperty property) {
        int checksum = 0;
        for (int i = 0; i < OPERATION_WARMUP_ITERATIONS; i++) {
            checksum += state.getValue(property)
                .hashCode();
        }
        blackhole = Integer.valueOf(checksum);

        long[] samples = new long[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            checksum = 0;
            long start = System.nanoTime();
            for (int i = 0; i < OPERATION_ITERATIONS; i++) {
                checksum += state.getValue(property)
                    .hashCode();
            }
            samples[round] = (System.nanoTime() - start) / OPERATION_ITERATIONS;
            blackhole = Integer.valueOf(checksum);
        }
        return median(samples);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static double medianGetValueAllocatedBytes(IBlockState state, IListedProperty property) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        for (int i = 0; i < OPERATION_WARMUP_ITERATIONS; i++) blackhole = state.getValue(property);

        double[] samples = new double[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < OPERATION_ITERATIONS; i++) blackhole = state.getValue(property);
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) OPERATION_ITERATIONS;
        }
        return median(samples);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static double medianWithPropertyNs(IBlockState initialState, IListedProperty property,
        Comparable<?>[] values) {
        IBlockState state = initialState;
        for (int i = 0; i < OPERATION_WARMUP_ITERATIONS; i++) {
            state = state.withProperty(property, (Comparable) values[i % values.length]);
        }
        blackhole = state;

        long[] samples = new long[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            state = initialState;
            long start = System.nanoTime();
            for (int i = 0; i < OPERATION_ITERATIONS; i++) {
                state = state.withProperty(property, (Comparable) values[i % values.length]);
            }
            samples[round] = (System.nanoTime() - start) / OPERATION_ITERATIONS;
            blackhole = state;
        }
        return median(samples);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static double medianWithPropertyAllocatedBytes(IBlockState initialState, IListedProperty property,
        Comparable<?>[] values) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        IBlockState state = initialState;
        for (int i = 0; i < OPERATION_WARMUP_ITERATIONS; i++) {
            state = state.withProperty(property, (Comparable) values[i % values.length]);
        }
        blackhole = state;

        double[] samples = new double[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            state = initialState;
            long before = allocatedBytes();
            for (int i = 0; i < OPERATION_ITERATIONS; i++) {
                state = state.withProperty(property, (Comparable) values[i % values.length]);
            }
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) OPERATION_ITERATIONS;
            blackhole = state;
        }
        return median(samples);
    }

    private static Object allocationBean() {
        try {
            Class<?> allocationBeanClass = Class.forName("com.sun.management.ThreadMXBean");
            Object bean = ManagementFactory.getThreadMXBean();
            if (!allocationBeanClass.isInstance(bean)
                || !((Boolean) allocationBeanClass.getMethod("isThreadAllocatedMemorySupported")
                    .invoke(bean))) {
                return null;
            }
            if (!((Boolean) allocationBeanClass.getMethod("isThreadAllocatedMemoryEnabled")
                .invoke(bean))) {
                allocationBeanClass.getMethod("setThreadAllocatedMemoryEnabled", boolean.class)
                    .invoke(bean, true);
            }
            return bean;
        } catch (ReflectiveOperationException | SecurityException ignored) {
            return null;
        }
    }

    private static Method allocationMethod() {
        if (ALLOCATION_BEAN == null) return null;
        try {
            return Class.forName("com.sun.management.ThreadMXBean")
                .getMethod("getThreadAllocatedBytes", long.class);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static long allocatedBytes() {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        try {
            return ((Long) THREAD_ALLOCATED_BYTES.invoke(
                ALLOCATION_BEAN,
                Thread.currentThread()
                    .getId())).longValue();
        } catch (ReflectiveOperationException ignored) {
            return -1;
        }
    }

    private static long median(long[] samples) {
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static double median(double[] samples) {
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static synchronized void writeResults(List<String> rows) {
        Path results = Paths.get("logs", RESULTS_FILE);
        try {
            Files.createDirectories(results.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(
                results,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
                for (String row : rows) {
                    writer.write(row);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not write blockstate benchmark results to " + results, e);
        }
    }

    private static StorageFixture createStorageFixture(BlockBlockStateTest block, int entryCount) {
        BlockStateStorage storage = new BlockStateStorage();
        int[] x = new int[entryCount];
        int[] y = new int[entryCount];
        int[] z = new int[entryCount];
        IBlockState[] replacements = new IBlockState[entryCount];

        EnumDye[] colors = EnumDye.values();
        int nonDefaultColorCount = colors.length - 1;
        IBlockState defaultState = block.okcore$getDefaultState();

        for (int i = 0; i < entryCount; i++) {
            // Cover unique coordinates in the 16x16x16 section index space.
            x[i] = i & 0xF;
            y[i] = i >>> 8 & 0xF;
            z[i] = i >>> 4 & 0xF;

            EnumDye initialColor = colors[1 + i % nonDefaultColorCount];
            EnumDye replacementColor = colors[1 + (i + 1) % nonDefaultColorCount];
            IBlockState initial = defaultState.withProperty(BlockBlockStateTest.COLOR, initialColor);
            replacements[i] = defaultState.withProperty(BlockBlockStateTest.COLOR, replacementColor);
            storage.setBlockState(x[i], y[i], z[i], initial);
        }

        return new StorageFixture(storage, x, y, z, replacements);
    }

    private static double medianStorageGetNs(StorageFixture fixture, boolean permuted) {
        runStorageGet(fixture, permuted, STORAGE_WARMUP_ITERATIONS);
        double[] samples = new double[STORAGE_ROUNDS];
        for (int round = 0; round < STORAGE_ROUNDS; round++) {
            long start = System.nanoTime();
            runStorageGet(fixture, permuted, STORAGE_MEASURE_ITERATIONS);
            samples[round] = (System.nanoTime() - start) / (double) STORAGE_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static void runStorageGet(StorageFixture fixture, boolean permuted, int iterations) {
        long checksum = 0;
        int mask = fixture.size - 1;
        for (int i = 0; i < iterations; i++) {
            int index = permuted ? i * 7919 & mask : i & mask;
            IBlockState state = fixture.storage.getBlockState(fixture.x[index], fixture.y[index], fixture.z[index]);
            checksum += state == null ? 0 : System.identityHashCode(state);
        }
        blackhole = Long.valueOf(checksum);
    }

    private static double medianStorageHasStateNs(StorageFixture fixture) {
        runStorageHasState(fixture, STORAGE_WARMUP_ITERATIONS);
        double[] samples = new double[STORAGE_ROUNDS];
        for (int round = 0; round < STORAGE_ROUNDS; round++) {
            long start = System.nanoTime();
            runStorageHasState(fixture, STORAGE_MEASURE_ITERATIONS);
            samples[round] = (System.nanoTime() - start) / (double) STORAGE_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static void runStorageHasState(StorageFixture fixture, int iterations) {
        long checksum = 0;
        int mask = fixture.size - 1;
        for (int i = 0; i < iterations; i++) {
            int index = i * 7919 & mask;
            if (fixture.storage.hasState(fixture.x[index], fixture.y[index], fixture.z[index])) {
                checksum++;
            }
        }
        blackhole = Long.valueOf(checksum);
    }

    private static double medianStorageSetStateNs(StorageFixture fixture) {
        runStorageSetState(fixture, STORAGE_WARMUP_ITERATIONS);
        double[] samples = new double[STORAGE_ROUNDS];
        for (int round = 0; round < STORAGE_ROUNDS; round++) {
            long start = System.nanoTime();
            runStorageSetState(fixture, STORAGE_MEASURE_ITERATIONS);
            samples[round] = (System.nanoTime() - start) / (double) STORAGE_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static void runStorageSetState(StorageFixture fixture, int iterations) {
        long checksum = 0;
        int mask = fixture.size - 1;
        for (int i = 0; i < iterations; i++) {
            int index = i * 7919 & mask;
            fixture.storage
                .setBlockState(fixture.x[index], fixture.y[index], fixture.z[index], fixture.replacements[index]);
            checksum += fixture.storage.size();
        }
        blackhole = Long.valueOf(checksum);
    }

    private static double medianStorageForEachNsPerEntry(StorageFixture fixture) {
        int passes = Math.max(1, STORAGE_ITERATION_VISITS / fixture.size);
        long[] checksum = new long[1];
        java.util.function.BiConsumer<Short, IBlockState> visitor = (location,
            state) -> checksum[0] += Short.toUnsignedInt(location) + System.identityHashCode(state);

        runStorageForEach(fixture, passes, visitor, checksum);
        double[] samples = new double[STORAGE_ROUNDS];
        for (int round = 0; round < STORAGE_ROUNDS; round++) {
            long start = System.nanoTime();
            runStorageForEach(fixture, passes, visitor, checksum);
            long elapsed = System.nanoTime() - start;
            samples[round] = elapsed / (double) (passes * fixture.size);
        }
        return median(samples);
    }

    private static void runStorageForEach(StorageFixture fixture, int passes,
        java.util.function.BiConsumer<Short, IBlockState> visitor, long[] checksum) {
        checksum[0] = 0;
        for (int pass = 0; pass < passes; pass++) {
            fixture.storage.forEach(visitor);
        }
        blackhole = Long.valueOf(checksum[0]);
    }

    private static double medianNumberingEncodeNs(IBlockState state) {
        int checksum = 0;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) {
            int[] values = SavedValueNumbers.numberSavedValues(state);
            checksum += values[0];
        }
        blackhole = Integer.valueOf(checksum);

        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            checksum = 0;
            long start = System.nanoTime();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++) {
                int[] values = SavedValueNumbers.numberSavedValues(state);
                checksum += values[0];
            }
            samples[round] = (System.nanoTime() - start) / (double) NUMBERING_MEASURE_ITERATIONS;
            blackhole = Integer.valueOf(checksum);
        }
        return median(samples);
    }

    private static double medianNumberingEncodeAllocatedBytes(IBlockState state) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) blackhole = SavedValueNumbers.numberSavedValues(state);
        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++)
                blackhole = SavedValueNumbers.numberSavedValues(state);
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) NUMBERING_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static double medianNumberingDecodeAllocatedBytes(IBlockState initialState, int[] savedNumbers) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++)
            blackhole = SavedValueNumbers.readSavedValues(initialState, savedNumbers);
        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++)
                blackhole = SavedValueNumbers.readSavedValues(initialState, savedNumbers);
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) NUMBERING_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static double medianNumberingSerializeNbtAllocatedBytes(IBlockState state) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) blackhole = state.serialize();
        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++) blackhole = state.serialize();
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) NUMBERING_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static double medianNumberingDeserializeNbtAllocatedBytes(IBlockState initialState,
        NBTTagCompound serialized) {
        if (THREAD_ALLOCATED_BYTES == null) return -1;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) blackhole = initialState.deserialize(serialized);
        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            long before = allocatedBytes();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++) blackhole = initialState.deserialize(serialized);
            long after = allocatedBytes();
            samples[round] = before < 0 || after < 0 ? -1 : (after - before) / (double) NUMBERING_MEASURE_ITERATIONS;
        }
        return median(samples);
    }

    private static double medianNumberingDecodeNs(IBlockState initialState, int[] savedNumbers) {
        int checksum = 0;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) {
            checksum += System.identityHashCode(SavedValueNumbers.readSavedValues(initialState, savedNumbers));
        }
        blackhole = Integer.valueOf(checksum);

        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            checksum = 0;
            long start = System.nanoTime();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++) {
                checksum += System.identityHashCode(SavedValueNumbers.readSavedValues(initialState, savedNumbers));
            }
            samples[round] = (System.nanoTime() - start) / (double) NUMBERING_MEASURE_ITERATIONS;
            blackhole = Integer.valueOf(checksum);
        }
        return median(samples);
    }

    private static double medianNumberingSerializeNbtNs(IBlockState state) {
        int checksum = 0;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) checksum += state.serialize()
            .hashCode();
        blackhole = Integer.valueOf(checksum);

        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            checksum = 0;
            long start = System.nanoTime();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++) checksum += state.serialize()
                .hashCode();
            samples[round] = (System.nanoTime() - start) / (double) NUMBERING_MEASURE_ITERATIONS;
            blackhole = Integer.valueOf(checksum);
        }
        return median(samples);
    }

    private static double medianNumberingDeserializeNbtNs(IBlockState initialState, NBTTagCompound serialized) {
        int checksum = 0;
        for (int i = 0; i < NUMBERING_WARMUP_ITERATIONS; i++) {
            checksum += System.identityHashCode(initialState.deserialize(serialized));
        }
        blackhole = Integer.valueOf(checksum);

        double[] samples = new double[NUMBERING_ROUNDS];
        for (int round = 0; round < NUMBERING_ROUNDS; round++) {
            checksum = 0;
            long start = System.nanoTime();
            for (int i = 0; i < NUMBERING_MEASURE_ITERATIONS; i++) {
                checksum += System.identityHashCode(initialState.deserialize(serialized));
            }
            samples[round] = (System.nanoTime() - start) / (double) NUMBERING_MEASURE_ITERATIONS;
            blackhole = Integer.valueOf(checksum);
        }
        return median(samples);
    }

    private static void writeNumberingResults(List<String> rows) {
        Path results = Paths.get("logs", NUMBERING_RESULTS_FILE);
        try {
            Files.createDirectories(results.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(
                results,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
                for (String row : rows) {
                    writer.write(row);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not write blockstate numbering benchmark results to " + results, e);
        }
    }

    private static double medianStorageCopyNsPerEntry(StorageFixture fixture) {
        for (int i = 0; i < 2; i++) {
            blackhole = Long.valueOf(
                fixture.storage.copy()
                    .size());
        }

        double[] samples = new double[STORAGE_ROUNDS];
        for (int round = 0; round < STORAGE_ROUNDS; round++) {
            long start = System.nanoTime();
            BlockStateStorage copy = fixture.storage.copy();
            samples[round] = (System.nanoTime() - start) / (double) fixture.size;
            blackhole = Long.valueOf(copy.size());
        }
        return median(samples);
    }

    private static void writeStorageResults(List<String> rows) {
        Path results = Paths.get("logs", STORAGE_RESULTS_FILE);
        try {
            Files.createDirectories(results.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(
                results,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
                for (String row : rows) {
                    writer.write(row);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not write blockstate storage benchmark results to " + results, e);
        }
    }

    private static final class StorageFixture {

        private final BlockStateStorage storage;
        private final int[] x;
        private final int[] y;
        private final int[] z;
        private final IBlockState[] replacements;
        private final int size;

        private StorageFixture(BlockStateStorage storage, int[] x, int[] y, int[] z, IBlockState[] replacements) {
            this.storage = storage;
            this.x = x;
            this.y = y;
            this.z = z;
            this.replacements = replacements;
            this.size = x.length;
        }
    }

    private static final class Scenario {

        private final String name;
        private final IListedProperty<?>[] properties;
        private final IListedProperty<?> targetProperty;
        private final Comparable<?>[] values;

        private Scenario(String name, IListedProperty<?>[] properties, IListedProperty<?> targetProperty,
            Comparable<?>[] values) {
            this.name = name;
            this.properties = properties;
            this.targetProperty = targetProperty;
            this.values = values;
        }
    }
}
