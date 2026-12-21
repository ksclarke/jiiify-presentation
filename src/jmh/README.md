# JSON Serialization Micro-Benchmarks

This directory contains opt-in micro-benchmarks for the project's JSON serialization layer—specifically the
[`avaje-jsonb`](https://avaje.io/jsonb/) adapters in `info.freelibrary.iiif.presentation.v3.utils.json`, which serialize and
deserialize [IIIF Presentation API 3.0](https://iiif.io/api/presentation/3.0/) model objects (such as `Manifest`, 
`Canvas`, and annotations).

The benchmarks are **not** part of a normal Maven build. `src/jmh/java` is only added as a test source root and
compiled when the `benchmark` Maven profile (`-Pbenchmark` in `pom.xml`) is active, so regular builds, checks, and
tests are unaffected.

For complete setup, profiling, and GraalVM native-image instructions, see
[`docs/content/en/docs/benchmarks/_index.md`](../../docs/content/en/docs/benchmarks/_index.md).

## Why These Benchmarks Exist

They turn performance work on the `avaje-jsonb` adapters from guesswork into repeatable measurements across both the
**JVM** (via [JMH](https://github.com/openjdk/jmh)) and **GraalVM native images**:

- **Latency (`us/op`):** Average time to read, write, tree-parse, or tokenize realistic IIIF manifests.
- **Allocation & GC pressure (`-prof gc` → `gc.alloc.rate.norm` in `B/op`):** Bytes allocated per operation—the most
  stable metric across runs and a strong indicator of GC overhead (especially important for native images).
- **Hotspot profiling (`-prof jfr`):** Java Flight Recorder profiles (`profile.jfr`) showing which adapters and methods
  consume CPU time.
- **Native-image footprint:** AOT read latency (`avg_us_per_read`), binary size (`target/avaje-benchmark`), peak RSS
  memory, and reflection/reachability metadata (`target/jmh/avaje-agent/reachability-metadata.json`).

## Files in This Directory

| File                          | Role                                                                                                                                                                                                                                     |
|-------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `SerializationBenchmark.java` | Main JMH benchmark suite measuring `avajeRead`, `avajeWrite`, `avajeTree`, and `avajeTokenFloor` on the JVM.                                                                                                                             |
| `BenchmarkCorpus.java`        | Input generator and loader (`main` method). Reads IIIF Cookbook fixtures from `src/test/resources/cookbook`, verifies `avaje-jsonb` can parse them, and writes `target/jmh/cookbook-manifests.txt` and `target/jmh/large-manifest.json`. |
| `BenchmarkOps.java`           | Shared helper encapsulating the `IIIFJsonb.standard()` read, write, `JsonTree` parse, and raw skip operations timed by the benchmarks.                                                                                                   |
| `AvajeNativeBenchmark.java`   | Plain `main`-method benchmark (no JMH runtime) compiled into a standalone GraalVM native image (`target/avaje-benchmark`) to measure native read performance and footprint.                                                              |
| `NativeTimer.java`            | Simple warmup + timed loop (20 untimed warmup reads, 50 timed reads by default) used by `AvajeNativeBenchmark`.                                                                                                                          |

## Datasets and Benchmarks

### Datasets

`BenchmarkCorpus` prepares two datasets under `target/jmh`:

- **`cookbook`:** 77 real-world IIIF Cookbook manifests from `src/test/resources/cookbook` (`0229-behavior-ranges` is
  skipped because its root ID has a trailing space, which the library rejects). One JMH operation processes all 77
  manifests, measuring IIIF feature breadth and per-document overhead on small manifests.
- **`large`:** One synthetic ~1.6 MB manifest with 1,000 canvases built by repeating cookbook canvases with unique IDs
  (`structures` and `start` omitted). One JMH operation processes this single manifest, measuring scaling, sustained
  throughput, and allocation pressure on large documents.

### Benchmark Methods (`SerializationBenchmark`)

The four benchmarks form a cost ladder that isolates where time and memory are spent:

1. **`avajeTokenFloor`** — Tokenizes and skips JSON via `JsonReader.skipValue()` without building any objects. This
   establishes the theoretical lower bound for raw `avaje-jsonb` parsing.
2. **`avajeTree`** — Parses JSON into the adapters' internal `JsonTree` (`JsonTrees.parse(...)`).
3. **`avajeRead`** — Full deserialization into `Manifest` model objects via `IIIFJsonb.standard()`.
4. **`avajeWrite`** — Full serialization from `Manifest` model objects back to JSON via `IIIFJsonb.standard()`.

## Comparisons These Benchmarks Enable

1. **Before vs. after a change (regression & optimization tracking):** Run JMH with `-prof gc -rf json -rff <file>`
   before and after a change on the same machine, then drop both JSON files into
   the [JMH Visualizer](https://jmh.morethan.io/) to compare time and allocation deltas side by side.
2. **Layer-by-layer deserialization breakdown:** Comparing `avajeTokenFloor` → `avajeTree` → `avajeRead` shows how much
   cost is raw JSON parsing vs. building the intermediate `JsonTree` (used by tree-first adapters such as
   `ManifestReader` and `CanvasAdapter`) vs. constructing model objects. If you refactor hot adapters from tree-first to
   streaming directly from `JsonReader`, you can track `avajeRead` moving closer to `avajeTokenFloor` and measure the
   drop in `gc.alloc.rate.norm`.
3. **Workload shape (`cookbook` vs. `large`):** Reveals whether a change improves small-document overhead,
   large-document throughput, or both.
4. **JVM (JIT) vs. GraalVM native image (AOT):** Comparing `SerializationBenchmark.avajeRead` (`-p myDataset=large`)
   against `AvajeNativeBenchmark` shows how the same read path behaves under JIT vs. AOT compilation.
5. **Dependency and runtime upgrades:** Verifies how upgrades to `avaje-jsonb`, the JDK, or GraalVM affect latency,
   allocations, and native binary size.

## Quick Start (JVM)

Run all commands from the project root (using `mvn` or `mvnd`, with JDK 25+):

```shell
# 1. Compile benchmarks and capture the test classpath
mvn -B -q -Pbenchmark test-compile -Dgpg.skip
mvn -B -q -Pbenchmark dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/jmh-classpath.txt
CP="target/test-classes:target/classes:$(cat target/jmh-classpath.txt)"

# 2. Prepare the cookbook and large-manifest inputs under target/jmh
java -cp "$CP" info.freelibrary.iiif.presentation.v3.utils.json.BenchmarkCorpus

# 3. Run the full JMH suite with GC allocation metrics and save JSON results
java -cp "$CP" org.openjdk.jmh.Main SerializationBenchmark -prof gc -rf json -rff target/jmh/results.json
```

For a faster targeted run (for example, only `avajeRead` and `avajeWrite` on the `large` dataset):

```shell
java -cp "$CP" org.openjdk.jmh.Main 'SerializationBenchmark.avaje(Read|Write)' -p myDataset=large -prof gc
```

## Caveats When Interpreting Results

- **Compare on the same machine:** Absolute numbers are machine-dependent; always run baseline and candidate builds on
  the same hardware.
- **Use `-f 3` for modest changes:** The default `@Fork(1)` has roughly ±10% noise on wall-clock timing. Rerun with
  `-f 3` (three forks) when evaluating small changes, and treat `-prof gc`'s `gc.alloc.rate.norm` (`B/op`) as the most
  stable signal.
- **`Manifest`-focused scope:** The suite exercises `Manifest` serialization and all nested resources present in the
  cookbook manifests (canvases, annotation pages, ranges, services, etc.), but does not separately benchmark top-level
  `Collection` serialization.
- **`Blackhole` note:** The `@Benchmark` methods in `SerializationBenchmark` currently return `void` without passing
  returned values to a JMH `Blackhole`. While the operations are complex enough that the JIT is unlikely to eliminate
  them completely, consider returning the values or consuming them via `Blackhole` if you ever see unexpectedly fast
  results after an optimization.
