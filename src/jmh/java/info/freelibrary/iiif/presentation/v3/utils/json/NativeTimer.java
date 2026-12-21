package info.freelibrary.iiif.presentation.v3.utils.json;

import java.io.IOException;
import java.util.function.Function;

import info.freelibrary.iiif.presentation.v3.Manifest;

/**
 * The timing loop shared by the plain main-method benchmarks. It reads the large manifest in a timed loop and prints the
 * average time per read, after a short warm-up.
 */
final class NativeTimer {

    /** The default number of timed reads. */
    private static final int DEFAULT_ITERATIONS = 50;

    /** The number of untimed reads that let the JVM (or the native image's code) warm up. */
    private static final int WARMUP = 20;

    /** The number of nanoseconds in a microsecond. */
    private static final double NANOS_PER_MICRO = 1_000D;

    /**
     * Prevents instantiation of this helper.
     */
    private NativeTimer() {
    }

    /**
     * Times reads of the large manifest.
     *
     * @param aLibrary The library name, for the output line
     * @param aArgs An optional iteration count
     * @param aReader Reads one manifest JSON text
     * @throws IOException If the benchmark input cannot be read
     */
    static void run(final String aLibrary, final String[] aArgs, final Function<String, Manifest> aReader)
            throws IOException {
        final int iterations = aArgs.length > 0 ? Integer.parseInt(aArgs[0]) : DEFAULT_ITERATIONS;
        final String json = BenchmarkCorpus.largeManifest();

        for (int index = 0; index < WARMUP; index++) {
            aReader.apply(json);
        }

        final long start = System.nanoTime();

        for (int index = 0; index < iterations; index++) {
            aReader.apply(json);
        }

        final double micros = (System.nanoTime() - start) / NANOS_PER_MICRO / iterations;

        System.out.printf("library=%s iterations=%d avg_us_per_read=%.1f%n", aLibrary, iterations, micros);
    }
}
