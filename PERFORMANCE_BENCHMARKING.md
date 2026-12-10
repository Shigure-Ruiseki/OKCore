# Blockstate tests and performance benchmarks

OKCore uses two complementary layers for its native blockstate implementation.

## Correctness tests

The Horizon-QA test holders live under `src/main/java/ruiseki/okcore/gametest` so they are visible to the 1.7.10 server runtime and Horizon-QA's ASM discovery.

- `BlockStateGameTests` checks Cartesian state generation, listed-property lookups and transitions, the lazy compatibility properties view, NBT round-trips, unlisted metadata, equality across separate FastMap instances, and invalid property names/values.
- The holder methods are ordinary in-game server tests. Most fixtures construct containers with a vanilla block as an identity only; the world/chunk integration test uses OKCore's registered blockstate test block.

Horizon-QA is declared as `devOnlyNonPublishable` and the `ruiseki/okcore/gametest/**` package is excluded from JAR tasks. The test classes remain available to `runServer` without being shipped in OKCore's release artifacts.

## Performance benchmarks

The standalone Gradle benchmarks remain the primary microbenchmark and memory-analysis tools:

| Task | Measures |
| --- | --- |
| `fastMapBenchmark` | FastMap construction, memory, listed-property lookup/transitions, and mixed-radix index calculations |
| `blockStateStorageBenchmark` | Block-state storage map capacity, build time, and retained graph size |
| `blockStateContainerBenchmark` | Full container construction, retained graph size, getValue, and withProperty |

Horizon-QA adds an opt-in benchmark that runs inside the Minecraft server runtime:

- `BlockStatePerformanceGameTests` compares Boolean property counts, Integer property cardinalities, and one mixed-radix property layout.
- Each scenario uses warmup, three measurement rounds, and the median per-operation time.
- The CSV reports container build time, `getValue`, and `withProperty` in nanoseconds per operation.
- The benchmark is skipped unless `OKCORE_GAME_BENCHMARKS_ENABLED=true` is present in the environment or the matching JVM system property is set.

These in-game timings are useful for detecting differences in the real mod runtime, but should not be compared directly with standalone `JavaExec` measurements: their execution contexts and benchmark harnesses differ.

## Running locally

Run the correctness suite with Horizon-QA's CI runner:

```bash
./gradlew runServer \
  --mcJvmArgs=-Dhorizonqa.mode=ci \
  --mcJvmArgs="-Dhorizonqa.reportDir=${PWD}/build/horizonqa"
```

Run both correctness tests and the in-game performance scenarios:

```bash
OKCORE_GAME_BENCHMARKS_ENABLED=true ./gradlew runServer \
  --mcJvmArgs=-Dhorizonqa.mode=ci \
  --mcJvmArgs="-Dhorizonqa.reportDir=${PWD}/build/horizonqa"
```

Run the standalone microbenchmarks separately:

```bash
./gradlew fastMapBenchmark blockStateStorageBenchmark blockStateContainerBenchmark
```

## CI artifacts

The reusable build-and-test workflow runs the correctness holder in Horizon-QA CI mode. The separate blockstate benchmark job selects only the performance holder, so correctness tests are not repeated during the benchmark run. The blockstate benchmark workflow uploads:

- Standalone benchmark logs and Gradle test reports.
- Horizon-QA's `TEST-horizonqa.xml` and `horizonqa-result.json` under `build/horizonqa`.
- `run/server/logs/okcore-blockstate-game-benchmarks.csv` with the in-game timings.

The benchmark scenarios are diagnostic measurements, not performance thresholds. Establish a stable baseline on the same runner/runtime before introducing regression limits.
