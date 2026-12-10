package ruiseki.okcore.block.state;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.openjdk.jol.info.GraphLayout;

import com.google.common.collect.ImmutableMap;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;

/**
 * End-to-end baseline for the native BlockStateContainer implementation.
 *
 * <p>
 * Unlike FastMapBenchmark, this benchmark measures the actual container
 * construction path, including property sorting, Cartesian-product state
 * creation, FastMap initialization, and the retained object graph.
 * </p>
 *
 * <p>
 * Run explicitly with: ./gradlew blockStateContainerBenchmark
 * </p>
 *
 * <p>
 * This is a lightweight repeatable microbenchmark, not a substitute for
 * JMH. Compare results on the same JVM, machine, and runtime configuration.
 * </p>
 */
public final class BlockStateContainerBenchmark {

    private static final int[] PROPERTY_COUNTS = { 0, 2, 4, 6, 8 };
    private static final int WARMUP_ITERATIONS = 200_000;
    private static final int MEASURE_ITERATIONS = 1_000_000;
    private static final int MEASURE_ROUNDS = 7;
    private static final int BUILD_ROUNDS = 9;

    private static volatile long blackhole;

    private BlockStateContainerBenchmark() {}

    public static void main(String[] args) {
        System.out.println();
        System.out.println("BlockStateContainer end-to-end benchmark (median; JOL retained graph)");
        System.out.println("properties,states,container_graph_bytes,build_ns,get_value_ns,with_property_ns");

        for (int propertyCount : PROPERTY_COUNTS) {
            BlockStateContainer container = createContainer(propertyCount);
            int stateCount = container.getValidStates()
                .size();
            long retainedBytes = GraphLayout.parseInstance(container)
                .totalSize();
            long buildNs = medianBuildTime(propertyCount);

            double getValueNs = Double.NaN;
            double withPropertyNs = Double.NaN;
            if (propertyCount > 0) {
                BooleanProperty property = (BooleanProperty) container.getProperties()
                    .iterator()
                    .next();
                List<IBlockState> states = container.getValidStates();
                getValueNs = benchmarkGetValue(states, property);
                withPropertyNs = benchmarkWithProperty(states, property);
            }

            System.out.printf(
                Locale.ROOT,
                "%d,%d,%d,%d,%.3f,%.3f%n",
                propertyCount,
                stateCount,
                retainedBytes,
                buildNs,
                getValueNs,
                withPropertyNs);
        }

        if (blackhole == Long.MIN_VALUE) {
            System.out.println(blackhole);
        }
    }

    private static BlockStateContainer createContainer(int propertyCount) {
        IListedProperty<?>[] properties = new IListedProperty<?>[propertyCount];
        for (int i = 0; i < propertyCount; i++) {
            properties[i] = BooleanProperty.create("benchmark_" + i);
        }
        return new BlockStateContainer(null, properties, ImmutableMap.of());
    }

    private static long medianBuildTime(int propertyCount) {
        for (int i = 0; i < 3; i++) {
            blackhole += createContainer(propertyCount).getValidStates()
                .size();
        }

        long[] samples = new long[BUILD_ROUNDS];
        for (int i = 0; i < BUILD_ROUNDS; i++) {
            long start = System.nanoTime();
            BlockStateContainer container = createContainer(propertyCount);
            samples[i] = System.nanoTime() - start;
            blackhole += container.getValidStates()
                .size();
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static double benchmarkGetValue(List<IBlockState> states, BooleanProperty property) {
        runGetValue(states, property, WARMUP_ITERATIONS);
        return measure(() -> runGetValue(states, property, MEASURE_ITERATIONS));
    }

    private static void runGetValue(List<IBlockState> states, BooleanProperty property, int iterations) {
        long checksum = 0;
        int size = states.size();
        for (int i = 0; i < iterations; i++) {
            if (states.get(i % size)
                .getValue(property)) {
                checksum++;
            }
        }
        blackhole += checksum;
    }

    private static double benchmarkWithProperty(List<IBlockState> states, BooleanProperty property) {
        runWithProperty(states, property, WARMUP_ITERATIONS);
        return measure(() -> runWithProperty(states, property, MEASURE_ITERATIONS));
    }

    private static void runWithProperty(List<IBlockState> states, BooleanProperty property, int iterations) {
        long checksum = 0;
        int size = states.size();
        for (int i = 0; i < iterations; i++) {
            IBlockState result = states.get(i % size)
                .withProperty(property, (i & 1) == 0);
            checksum += System.identityHashCode(result);
        }
        blackhole += checksum;
    }

    private static double measure(Runnable operation) {
        double[] samples = new double[MEASURE_ROUNDS];
        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long start = System.nanoTime();
            operation.run();
            samples[i] = (System.nanoTime() - start) / (double) MEASURE_ITERATIONS;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }
}
