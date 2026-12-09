package ruiseki.okcore.block.state;

import java.util.Arrays;
import java.util.Locale;

import org.openjdk.jol.info.GraphLayout;

import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

/**
 * Benchmarks expected-capacity choices for the sparse short-key map used by
 * BlockStateStorage.
 *
 * Run explicitly with:
 * ./gradlew blockStateStorageBenchmark
 *
 * Keys and values are prepared outside the timed region. This isolates map
 * allocation and insertion from state construction and deserialization.
 */
public final class BlockStateStorageBenchmark {

    private static final int INPUT_COUNT = 4096;
    private static final int[] VALID_STATE_COUNTS = { 1, 4, 10, 32, 100, 500, 1000, 2000, 4096 };
    // -1 means use fastutil's default constructor.
    private static final int[] EXPECTED_CAPACITIES = { -1, 4, 8, 16, 64, INPUT_COUNT };
    private static final int WARMUP_ROUNDS = 5;
    private static final int MEASURE_ROUNDS = 9;

    private static volatile long blackhole;

    public static void main(String[] args) {
        System.out.println();
        System.out.println("BlockStateStorage capacity benchmark (build time is median total ns)");
        System.out.println("input_count,valid_states,expected_capacity,retained_bytes,build_ns");

        Object value = new Object();

        for (int validCount : VALID_STATE_COUNTS) {
            short[] locations = createLocations(validCount);

            for (int expectedCapacity : EXPECTED_CAPACITIES) {
                Short2ObjectOpenHashMap<Object> map = buildMap(locations, value, expectedCapacity);
                long retainedBytes = GraphLayout.parseInstance(map)
                    .totalSize();
                long buildNs = benchmarkBuild(locations, value, expectedCapacity);

                System.out.printf(
                    Locale.ROOT,
                    "%d,%d,%s,%d,%d%n",
                    INPUT_COUNT,
                    validCount,
                    expectedCapacity < 0 ? "default" : Integer.toString(expectedCapacity),
                    retainedBytes,
                    buildNs);
            }
        }

        if (blackhole == Long.MIN_VALUE) {
            System.out.println(blackhole);
        }
    }

    private static short[] createLocations(int count) {
        short[] locations = new short[count];
        for (int i = 0; i < count; i++) {
            locations[i] = (short) i;
        }
        return locations;
    }

    private static Short2ObjectOpenHashMap<Object> buildMap(short[] locations, Object value, int expectedCapacity) {
        Short2ObjectOpenHashMap<Object> map = expectedCapacity < 0 ? new Short2ObjectOpenHashMap<>()
            : new Short2ObjectOpenHashMap<>(expectedCapacity);

        for (short location : locations) {
            map.put(location, value);
        }

        return map;
    }

    private static long benchmarkBuild(short[] locations, Object value, int expectedCapacity) {
        for (int i = 0; i < WARMUP_ROUNDS; i++) {
            blackhole += buildMap(locations, value, expectedCapacity).size();
        }

        long[] samples = new long[MEASURE_ROUNDS];
        for (int i = 0; i < MEASURE_ROUNDS; i++) {
            long start = System.nanoTime();
            Short2ObjectOpenHashMap<Object> map = buildMap(locations, value, expectedCapacity);
            samples[i] = System.nanoTime() - start;
            blackhole += map.size();
        }

        Arrays.sort(samples);
        return samples[samples.length / 2];
    }
}
