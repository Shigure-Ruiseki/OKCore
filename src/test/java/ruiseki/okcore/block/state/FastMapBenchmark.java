package ruiseki.okcore.block.state;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.openjdk.jol.info.GraphLayout;

import com.google.common.collect.ImmutableMap;

import ruiseki.okcore.block.state.property.IListedProperty;
import ruiseki.okcore.block.state.property.IUnlistedProperty;
import ruiseki.okcore.block.state.property.listed.BooleanProperty;
import ruiseki.okcore.block.state.property.listed.IntegerProperty;

/**
 * Manual benchmark for FastMap memory, index decoding, and value lookup costs.
 *
 * Run explicitly with:
 * ./gradlew fastMapBenchmark
 *
 * Nanoseconds per operation retain fractional precision. The cardinality
 * section measures real state transitions across different property sizes.
 */
public final class FastMapBenchmark {

    private static final int WARMUP_ITERATIONS = 200_000;
    private static final int MEASURE_ITERATIONS = 1_000_000;
    private static final int MEASURE_ROUNDS = 7;
    private static volatile long blackhole;

    public static void main(String[] args) {
        FastMapBenchmark benchmark = new FastMapBenchmark();
        benchmark.benchmarkBooleanFastMap();
        benchmark.benchmarkValueCardinality();
    }

    private void benchmarkBooleanFastMap() {
        System.out.println();
        System.out.println("FastMap boolean benchmark (JOL retained graph; median ns/op)");
        System.out.println(
            "properties,states,fastmap_bytes,build_ns,direct_get_ns,state_get_ns,direct_with_ns,state_with_ns,weighted_index_ns,horner_index_ns");

        for (int propertyCount = 2; propertyCount <= 10; propertyCount += 2) {
            List<IListedProperty<?>> properties = createBooleanProperties(propertyCount);
            Snapshot snapshot = buildFast(properties);

            long fastBytes = GraphLayout.parseInstance(snapshot.fastMap, snapshot.states)
                .totalSize();
            long buildNs = medianBuildTime(properties);
            int propertyIndex = 0;
            IListedProperty<?> property = properties.get(propertyIndex);

            double directGetNs = benchmarkDirectGetValue(snapshot, propertyIndex);
            double stateGetNs = benchmarkStateGetValue(snapshot.states, property);
            double directWithNs = benchmarkDirectWith(snapshot, propertyIndex);
            double stateWithNs = benchmarkStateWithProperty(snapshot.states, property);

            int[] radices = createRadices(propertyCount);
            int[][] valueIndices = createIndexSamples(radices, 256);
            double weightedIndexNs = benchmarkWeightedIndex(radices, valueIndices);
            double hornerIndexNs = benchmarkHornerIndex(radices, valueIndices);

            System.out.printf(
                Locale.ROOT,
                "%d,%d,%d,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f%n",
                propertyCount,
                snapshot.states.size(),
                fastBytes,
                buildNs,
                directGetNs,
                stateGetNs,
                directWithNs,
                stateWithNs,
                weightedIndexNs,
                hornerIndexNs);
        }
    }

    private void benchmarkValueCardinality() {
        System.out.println();
        System.out.println("FastMap value cardinality benchmark (non-cached Integer lookup values)");
        System.out.println(
            "cardinality,fastmap_bytes,build_ns,state_get_ns,state_with_ns");

        for (int cardinality : new int[] { 2, 4, 5, 6, 7, 8, 16, 32 }) {
            IntegerProperty property = IntegerProperty
                .create("benchmark_cardinality_" + cardinality, 256, 256 + cardinality - 1);
            Snapshot snapshot = buildFast(property);
            Integer[] lookupValues = property.getAllowedValues().toArray(new Integer[0]);
            long buildNs = medianBuildTime(property);
            double stateGetNs = benchmarkIntegerStateGet(snapshot.states, property);
            double stateWithNs = benchmarkIntegerStateWith(snapshot.states, property, lookupValues);
            long fastMapBytes = GraphLayout.parseInstance(snapshot.fastMap, snapshot.states)
                .totalSize();

            System.out.printf(
                Locale.ROOT,
                "%d,%d,%d,%.3f,%.3f%n",
                cardinality,
                fastMapBytes,
                buildNs,
                stateGetNs,
                stateWithNs);
        }

        if (blackhole == Long.MIN_VALUE) {
            System.out.println(blackhole);
        }
    }

    private static List<IListedProperty<?>> createBooleanProperties(int count) {
        List<IListedProperty<?>> properties = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            properties.add(BooleanProperty.create("benchmark_" + i));
        }
        return properties;
    }

    private static Snapshot buildFast(List<IListedProperty<?>> properties) {
        List<BlockState> states = createBooleanStates(properties);
        return new Snapshot(states, new FastMap(properties, states));
    }

    private static Snapshot buildFast(IntegerProperty property) {
        List<BlockState> states = createSinglePropertyStates(property);
        return new Snapshot(states, new FastMap(List.of(property), states));
    }

    private static List<BlockState> createBooleanStates(List<IListedProperty<?>> properties) {
        int stateCount = 1 << properties.size();
        List<BlockState> states = new ArrayList<>(stateCount);
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> noUnlistedProperties = ImmutableMap.of();

        for (int stateIndex = 0; stateIndex < stateCount; stateIndex++) {
            ImmutableMap.Builder<IListedProperty<?>, Comparable<?>> values = ImmutableMap.builder();
            for (int propertyIndex = 0; propertyIndex < properties.size(); propertyIndex++) {
                values.put(properties.get(propertyIndex), (stateIndex & (1 << propertyIndex)) != 0);
            }
            states.add(new BlockState(null, values.build(), noUnlistedProperties));
        }
        return states;
    }

    private static List<BlockState> createSinglePropertyStates(IListedProperty<?> property) {
        List<BlockState> states = new ArrayList<>(
            property.getAllowedValues()
                .size());
        ImmutableMap<IUnlistedProperty<?>, Optional<?>> noUnlistedProperties = ImmutableMap.of();

        for (Object value : property.getAllowedValues()) {
            ImmutableMap<IListedProperty<?>, Comparable<?>> values = ImmutableMap
                .<IListedProperty<?>, Comparable<?>>builder()
                .put(property, (Comparable<?>) value)
                .build();
            states.add(new BlockState(null, values, noUnlistedProperties));
        }
        return states;
    }

    private static long medianBuildTime(IntegerProperty property) {
        long[] samples = new long[MEASURE_ROUNDS];
        for (int round = 0; round < MEASURE_ROUNDS; round++) {
            long start = System.nanoTime();
            Snapshot snapshot = buildFast(property);
            samples[round] = System.nanoTime() - start;
            blackhole += snapshot.states.size();
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static long medianBuildTime(List<IListedProperty<?>> properties) {
        long[] samples = new long[MEASURE_ROUNDS];
        for (int round = 0; round < MEASURE_ROUNDS; round++) {
            long start = System.nanoTime();
            Snapshot snapshot = buildFast(properties);
            samples[round] = System.nanoTime() - start;
            blackhole += snapshot.states.size();
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static double benchmarkDirectGetValue(Snapshot snapshot, int propertyIndex) {
        runDirectGetValue(snapshot, propertyIndex, WARMUP_ITERATIONS);
        return measure(() -> runDirectGetValue(snapshot, propertyIndex, MEASURE_ITERATIONS));
    }

    private static void runDirectGetValue(Snapshot snapshot, int propertyIndex, int iterations) {
        long checksum = 0;
        int mask = snapshot.states.size() - 1;
        for (int i = 0; i < iterations; i++) {
            Object value = snapshot.fastMap.getValue(i & mask, propertyIndex);
            checksum += Boolean.TRUE.equals(value) ? 1 : 0;
        }
        blackhole += checksum;
    }

    private static double benchmarkStateGetValue(List<BlockState> states, IListedProperty<?> property) {
        runStateGetValue(states, property, WARMUP_ITERATIONS);
        return measure(() -> runStateGetValue(states, property, MEASURE_ITERATIONS));
    }

    @SuppressWarnings("unchecked")
    private static void runStateGetValue(List<BlockState> states, IListedProperty<?> property, int iterations) {
        long checksum = 0;
        int mask = states.size() - 1;
        IListedProperty<Boolean> booleanProperty = (IListedProperty<Boolean>) property;
        for (int i = 0; i < iterations; i++) {
            checksum += Boolean.TRUE.equals(
                states.get(i & mask)
                    .getValue(booleanProperty)) ? 1 : 0;
        }
        blackhole += checksum;
    }

    private static double benchmarkDirectWith(Snapshot snapshot, int propertyIndex) {
        runDirectWith(snapshot, propertyIndex, WARMUP_ITERATIONS);
        return measure(() -> runDirectWith(snapshot, propertyIndex, MEASURE_ITERATIONS));
    }

    private static void runDirectWith(Snapshot snapshot, int propertyIndex, int iterations) {
        long checksum = 0;
        int mask = snapshot.states.size() - 1;
        for (int i = 0; i < iterations; i++) {
            BlockState result = snapshot.fastMap.with(i & mask, propertyIndex, (i & 1) == 0);
            checksum += System.identityHashCode(result);
        }
        blackhole += checksum;
    }

    private static double benchmarkStateWithProperty(List<BlockState> states, IListedProperty<?> property) {
        runStateWithProperty(states, property, WARMUP_ITERATIONS);
        return measure(() -> runStateWithProperty(states, property, MEASURE_ITERATIONS));
    }

    @SuppressWarnings("unchecked")
    private static void runStateWithProperty(List<BlockState> states, IListedProperty<?> property, int iterations) {
        long checksum = 0;
        int mask = states.size() - 1;
        IListedProperty<Boolean> booleanProperty = (IListedProperty<Boolean>) property;
        for (int i = 0; i < iterations; i++) {
            BlockState result = (BlockState) states.get(i & mask)
                .withProperty(booleanProperty, (i & 1) == 0);
            checksum += System.identityHashCode(result);
        }
        blackhole += checksum;
    }

    private static double benchmarkIntegerStateGet(List<BlockState> states, IntegerProperty property) {
        runIntegerStateGet(states, property, WARMUP_ITERATIONS);
        return measure(() -> runIntegerStateGet(states, property, MEASURE_ITERATIONS));
    }

    private static void runIntegerStateGet(List<BlockState> states, IntegerProperty property, int iterations) {
        long checksum = 0;
        int size = states.size();
        for (int i = 0; i < iterations; i++) {
            checksum += states.get(i % size)
                .getValue(property);
        }
        blackhole += checksum;
    }

    private static double benchmarkIntegerStateWith(
        List<BlockState> states,
        IntegerProperty property,
        Integer[] lookupValues) {
        runIntegerStateWith(states, property, lookupValues, WARMUP_ITERATIONS);
        return measure(() -> runIntegerStateWith(states, property, lookupValues, MEASURE_ITERATIONS));
    }

    private static void runIntegerStateWith(
        List<BlockState> states,
        IntegerProperty property,
        Integer[] lookupValues,
        int iterations) {
        long checksum = 0;
        int size = states.size();
        for (int i = 0; i < iterations; i++) {
            int nextValue = lookupValues[(i + 1) % size];
            BlockState result = (BlockState) states.get(i % size)
                .withProperty(property, Integer.valueOf(nextValue));
            checksum += System.identityHashCode(result);
        }
        blackhole += checksum;
    }

    /*
     * Isolates the arithmetic portion of mixed-radix encoding. The input
     * digits are precomputed so these measurements compare only the two
     * equivalent index-accumulation strategies, not property/value lookup.
     */
    private static int[] createRadices(int count) {
        int[] radices = new int[count];
        for (int i = 0; i < count; i++) {
            radices[i] = 2 + (i % 4);
        }
        return radices;
    }

    private static int[][] createIndexSamples(int[] radices, int sampleCount) {
        int[][] samples = new int[sampleCount][radices.length];
        int[] counters = new int[radices.length];
        for (int sample = 0; sample < sampleCount; sample++) {
            for (int dimension = 0; dimension < radices.length; dimension++) {
                samples[sample][dimension] = counters[dimension];
            }
            for (int dimension = radices.length - 1; dimension >= 0; dimension--) {
                if (++counters[dimension] < radices[dimension]) break;
                counters[dimension] = 0;
            }
        }
        return samples;
    }

    private static double benchmarkWeightedIndex(int[] radices, int[][] samples) {
        int[] strides = new int[radices.length];
        int stride = 1;
        for (int i = radices.length - 1; i >= 0; i--) {
            strides[i] = stride;
            stride *= radices[i];
        }
        runWeightedIndex(strides, samples, WARMUP_ITERATIONS);
        return measure(() -> runWeightedIndex(strides, samples, MEASURE_ITERATIONS));
    }

    private static void runWeightedIndex(int[] strides, int[][] samples, int iterations) {
        long checksum = 0;
        for (int n = 0; n < iterations; n++) {
            int[] digits = samples[n & (samples.length - 1)];
            int index = 0;
            for (int i = 0; i < strides.length; i++) {
                index += digits[i] * strides[i];
            }
            checksum += index;
        }
        blackhole += checksum;
    }

    private static double benchmarkHornerIndex(int[] radices, int[][] samples) {
        runHornerIndex(radices, samples, WARMUP_ITERATIONS);
        return measure(() -> runHornerIndex(radices, samples, MEASURE_ITERATIONS));
    }

    private static void runHornerIndex(int[] radices, int[][] samples, int iterations) {
        long checksum = 0;
        for (int n = 0; n < iterations; n++) {
            int[] digits = samples[n & (samples.length - 1)];
            int index = 0;
            for (int i = 0; i < radices.length; i++) {
                index = index * radices[i] + digits[i];
            }
            checksum += index;
        }
        blackhole += checksum;
    }

    private static double measure(Runnable operation) {
        double[] samples = new double[MEASURE_ROUNDS];
        for (int round = 0; round < MEASURE_ROUNDS; round++) {
            long start = System.nanoTime();
            operation.run();
            samples[round] = (System.nanoTime() - start) / (double) MEASURE_ITERATIONS;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    private static final class Snapshot {

        private final List<BlockState> states;
        private final FastMap fastMap;

        private Snapshot(List<BlockState> states, FastMap fastMap) {
            this.states = states;
            this.fastMap = fastMap;
        }
    }
}
