package ruiseki.okcore.gametest;

import java.io.BufferedWriter;
import java.io.IOException;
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

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.block.state.BlockStateContainer;
import ruiseki.okcore.block.state.IBlockState;
import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;

/**
 * Opt-in in-game microbenchmarks for native blockstate containers.
 *
 * The test is executed by Horizon-QA on the Minecraft server thread so the benchmark runs with the
 * actual mod runtime and classpath. The standalone JavaExec benchmarks remain the source of detailed
 * microbenchmark and memory measurements.
 */
@GameTestHolder("okcore")
public final class BlockStatePerformanceGameTests {

    private static final int BUILD_WARMUP_ITERATIONS = 2;
    private static final int BUILD_ITERATIONS = 8;
    private static final int OPERATION_WARMUP_ITERATIONS = 2_000;
    private static final int OPERATION_ITERATIONS = 10_000;
    private static final int ROUNDS = 3;
    private static final String RESULTS_FILE = "okcore-blockstate-game-benchmarks.csv";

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
        rows.add("scenario,property_count,state_count,build_ns,get_value_ns,with_property_ns");

        for (Scenario scenario : scenarios) {
            BlockStateContainer container = createContainer(scenario.properties);
            IBlockState initialState = container.getBaseState();

            double buildNs = medianBuildNs(scenario);
            double getValueNs = medianGetValueNs(initialState, scenario.targetProperty);
            double withPropertyNs = medianWithPropertyNs(initialState, scenario.targetProperty, scenario.values);

            rows.add(
                String.format(
                    Locale.ROOT,
                    "%s,%d,%d,%.3f,%.3f,%.3f",
                    scenario.name,
                    scenario.properties.length,
                    container.getValidStates()
                        .size(),
                    buildNs,
                    getValueNs,
                    withPropertyNs));

            System.out.println("[OKCore blockstate benchmark] " + rows.get(rows.size() - 1));
        }

        writeResults(rows);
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

        return new Scenario(
            "boolean_" + propertyCount,
            properties,
            properties[0],
            new Comparable<?>[] { Boolean.FALSE, Boolean.TRUE });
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

    private static long median(long[] samples) {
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
