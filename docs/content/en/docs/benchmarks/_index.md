---
title: Micro Benchmarks
description: How to run the JSON serialization micro benchmarks and read their results
weight: 11
---

JPv3 has a small set of micro benchmarks that compare its two JSON code paths: the Jackson-based `JSON` utility (the
library's public default) and the avaje-jsonb adapters in the `info.freelibrary.iiif.presentation.v3.jsonb` package.
They measure reading, writing and tree building on the JVM with [JMH](https://github.com/openjdk/jmh), and reading in
GraalVM native images.

The benchmarks are opt-in. Their sources live in `src/jmh/java` and are only compiled when the `benchmark` Maven profile
is active, so a normal build doesn't compile, check or run them.

## Requirements

- A GraalVM JDK 25 (for example GraalVM CE 25.0.2) as the active `java`. Plain JDK 25 is enough for the JVM benchmarks,
  but the native benchmarks need GraalVM's `native-image` and its tracing agent.
- Maven. The examples use `mvnd` (the Maven daemon); plain `mvn` works the same way.
- All commands are run from the project root. The benchmark code finds its inputs with paths relative to it
  (`src/test/resources/cookbook` and `target/jmh`).

## What is measured

The inputs are prepared by `BenchmarkCorpus` from the IIIF cookbook fixtures:

| Dataset    | Contents                                                                                              |
|------------|-------------------------------------------------------------------------------------------------------|
| `cookbook` | The 77 cookbook manifests that both libraries can read (`0229-behavior-ranges` is skipped because its root ID has a trailing space, which the avaje path rejects) |
| `large`    | One synthetic 1.6 MB manifest with 1,000 canvases copied from the cookbook with unique IDs             |

The JMH class `SerializationBenchmark` has these benchmarks. Each one processes the whole dataset once per operation;
for the `cookbook` dataset an operation is all 77 manifests.

| Benchmark              | What it does                                                                  |
|------------------------|-------------------------------------------------------------------------------|
| `jacksonRead`          | `JSON.readValue(json, Manifest.class)`                                        |
| `avajeRead`            | Reads a `Manifest` through `IIIFJsonb.standard()`                             |
| `jacksonWriteCompact`  | Writes with Jackson without indentation                                       |
| `jacksonWriteIndented` | Writes with `JSON.writeValueAsString`, the indented default of the public API |
| `avajeWrite`           | Writes a `Manifest` through `IIIFJsonb.standard()`                            |
| `jacksonTree`          | Parses into a Jackson `JsonNode` tree only                                    |
| `avajeTree`            | Parses into the avaje path's own `JsonTree` only                              |
| `avajeTokenFloor`      | Tokenizes with avaje without building anything, as a lower bound for parsing  |

The settings are in annotations on the class: average time per operation in microseconds, one fork, three 2-second
warm-up iterations and five 2-second measurement iterations.

The native benchmarks, `AvajeNativeBenchmark` and `JacksonNativeBenchmark`, are plain `main` programs. Each reads the
large manifest 20 times untimed, then a given number of times timed (50 by default), and prints the average.

## Running the JVM benchmarks

Compile the benchmark sources and write out the test classpath (once, and again after changing code or dependencies):

```shell
mvnd -B -q -Pbenchmark test-compile -Dgpg.skip
mvnd -B -q -Pbenchmark dependency:build-classpath -Dmdep.includeScope=test -Dmdep.outputFile=target/jmh-classpath.txt
CP="target/test-classes:target/classes:$(cat target/jmh-classpath.txt)"
```

Prepare the inputs. This writes `target/jmh/cookbook-manifests.txt` and `target/jmh/large-manifest.json`, and checks
that both libraries can read every input:

```shell
java -cp "$CP" info.freelibrary.iiif.presentation.v3.jsonb.BenchmarkCorpus
```

Run all the benchmarks, with allocation measurement, and save the results as JSON (this takes about five minutes):

```shell
java -cp "$CP" org.openjdk.jmh.Main SerializationBenchmark -prof gc -rf json -rff target/jmh/results.json
```

### Useful JMH options

JMH options given on the command line override the annotations on the class.

| Option                                   | Effect                                                                     |
|------------------------------------------|----------------------------------------------------------------------------|
| `-l`                                     | List the benchmarks                                                        |
| `'SerializationBenchmark.(avaje\|jackson)Read'` | Run only the benchmarks whose names match the regular expression    |
| `-p myDataset=large`                     | Run only one dataset (`cookbook` or `large`)                               |
| `-wi 1 -w 1s -i 1 -r 1s`                 | One short warm-up and measurement iteration, for a quick check that it runs |
| `-f 3`                                   | Three forks instead of one, for more reliable numbers                      |
| `-prof gc`                               | Add allocation and garbage collection figures                              |
| `-prof jfr`                              | Record a Java Flight Recorder file per benchmark, for profiling            |
| `-rf json -rff <file>`                   | Save the results as JSON (`-rf csv` for CSV)                               |
| `-lprof`                                 | List the profilers available on this machine                               |
| `-h`                                     | Show all options                                                           |

For example, a quick comparison of the two read paths on the large manifest:

```shell
java -cp "$CP" org.openjdk.jmh.Main 'SerializationBenchmark.(avaje|jackson)Read' -p myDataset=large -prof gc
```

## Reading the JMH results

At the end of a run JMH prints a summary table:

```text
Benchmark                                             (myDataset)  Mode  Cnt        Score     Error   Units
SerializationBenchmark.avajeRead                            large  avgt    5    16659.123 ± 412.345   us/op
SerializationBenchmark.avajeRead:gc.alloc.rate.norm         large  avgt    5 41523456.789 ±   0.123    B/op
...
```

- **Score** is the average time for one operation, in microseconds (`us/op`). Lower is better. An operation covers the
  whole dataset, so a `cookbook` score is the time to process all 77 manifests.
- **Error** is the 99.9% confidence interval. With one fork and short iterations, treat differences under about 10% as
  noise; rerun with `-f 3` before drawing conclusions from small differences.
- **`gc.alloc.rate.norm`** (with `-prof gc`) is the memory allocated per operation, in bytes. It's the most stable
  number in the table and a good guide to pressure on the garbage collector, especially for native images.
- `gc.alloc.rate`, `gc.count` and `gc.time` depend on the machine and the run length; use them only for comparisons
  within one run.

The JSON file written with `-rf json -rff` holds the same data plus the JVM, its arguments and the raw iteration
scores. To view it graphically, open the [JMH Visualizer](https://jmh.morethan.io/) and drop the file on the page.
To compare two runs, for example before and after a change, save each run to its own file and drop both files on the
visualizer; it shows the change for every benchmark.

### Profiling with Java Flight Recorder

To see where the time goes, add `-prof jfr` and limit the run to the benchmark of interest:

```shell
java -cp "$CP" org.openjdk.jmh.Main SerializationBenchmark.avajeRead -p myDataset=large -prof jfr
```

JMH prints where it saved the recording (a `profile.jfr` file in a directory named after the benchmark). Open it in
[JDK Mission Control](https://www.oracle.com/java/technologies/jdk-mission-control.html) and look at the method
profiling view, or get a quick text summary with the JDK's `jfr` tool:

```shell
jfr print --events jdk.ExecutionSample <path to profile.jfr> | less
jfr summary <path to profile.jfr>
```

## Running the native-image benchmarks

The native benchmarks need the inputs from `BenchmarkCorpus` and the classpath `CP` from the JVM steps above.

First run each benchmark once on the JVM with GraalVM's tracing agent. This records the reflection and resource
configuration each native image needs, in `target/jmh/avaje-agent` and `target/jmh/jackson-agent`:

```shell
for lib in Avaje Jackson; do
  java -agentlib:native-image-agent=config-output-dir=target/jmh/$(echo $lib | tr A-Z a-z)-agent \
    -cp "$CP" info.freelibrary.iiif.presentation.v3.jsonb.${lib}NativeBenchmark 1
done
```

Then build both images. This takes several minutes and writes `target/avaje-benchmark` and `target/jackson-benchmark`:

```shell
mvnd -B -Pbenchmark package -DskipTests -Dgpg.skip -Dcheckstyle.skip -Dpmd.skip -Dmaven.javadoc.skip=true
```

Run them, giving the number of timed reads:

```shell
target/avaje-benchmark 100
target/jackson-benchmark 100
```

Each prints one line, for example:

```text
library=avaje iterations=100 avg_us_per_read=39123.4
```

`avg_us_per_read` is the average time to read the large manifest once, in microseconds. Run each image a few times and
compare ranges rather than single numbers.

Other figures worth comparing:

- **Binary size:** `ls -lh target/avaje-benchmark target/jackson-benchmark`
- **Peak memory:** `/usr/bin/time -v target/avaje-benchmark 20` (the "Maximum resident set size" line)
- **Reflection configuration needed:** the entries in `target/jmh/avaje-agent/reachability-metadata.json` and
  `target/jmh/jackson-agent/reachability-metadata.json`

### Notes on the native build

- The avaje image leaves out the library's shipped native-image metadata (which is written for Jackson) and uses only
  its own trace. The Jackson image uses the shipped metadata plus its own trace, because the shipped metadata alone
  doesn't cover every model class the large manifest needs.
- The native build plugin only accepts classpath entries that exist as files, so the profile copies the runtime jars to
  `target/benchmark-lib` and lists each one in `pom.xml`. If you add a runtime dependency to the project, add its jar
  to that list too, or the native build will fail with missing classes.
- Rerun the tracing step whenever the benchmark or the code it reaches changes, so the traces stay complete.

## Recorded results

The results of the runs made so far, with the machine and JDK used, are in the benchmark sections of `SPIKE.md` at the
root of the repository. Numbers from different machines aren't comparable; when checking a change, run the benchmarks
before and after it on the same machine.
