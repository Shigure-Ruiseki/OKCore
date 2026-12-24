# Saved block-state numbering benchmark

This benchmark runs inside the Minecraft 1.7.10 server through HorizonQA, using a registered OKCore block state. It compares the stable numeric numbering path in `SavedValueNumbers` against the previous string-valued NBT `serialize()`/`deserialize()` path.

## Recorded result

Recorded on 2026-12-24 using OpenJDK 17.0.21.1, Windows, Intel Core i5-14400F.

| Operation | Numeric numbering | Legacy NBT | Improvement |
| --- | ---: | ---: | ---: |
| Encode | 45.570 ns/op | 277.844 ns/op | 6.10x faster |
| Decode | 74.560 ns/op | 167.414 ns/op | 2.24x faster |
| Encode allocation | 24.001 B/op | 288.001 B/op | 91.7% less |

The numeric decode path allocated approximately 0.001 B/op in this run (measurement noise; effectively zero). Legacy NBT decode also measured approximately 0.001 B/op for this already-initialized fixture.

## Method

The in-game benchmark is implemented by `ruiseki.okcore.gametest.BlockStatePerformanceGameTests`:

- `benchmarkSavedValueNumbers` measures numeric encode/decode against the previous NBT serialization path.
- `benchmarkBlockStateStorage` measures sparse section storage operations at 16, 64, 256, 1024, and 4096 entries.
- `benchmarkBlockStateScenarios` measures FastMap state construction and access across several property cardinalities.

Numbering measurements use 5,000 warmup operations, 50,000 measured operations per sample, and the median of 5 samples. Allocation is measured for the current server thread using `com.sun.management.ThreadMXBean#getThreadAllocatedBytes`.

Set `OKCORE_GAME_BENCHMARKS_ENABLED=true` in the server process environment to enable the opt-in benchmark GameTests. Results are written under `run/server/logs/`.

## Interpretation

The allocation column is transient allocation per operation, not retained heap size. The timing figures are in-game microbenchmark results from one machine and one JVM; they are useful for comparing these two implementations under the same runtime, but should not be treated as universal throughput guarantees. This run does not measure retained heap size or compressed region-file size.
