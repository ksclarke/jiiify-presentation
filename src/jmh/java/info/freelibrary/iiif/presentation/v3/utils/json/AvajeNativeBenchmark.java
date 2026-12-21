package info.freelibrary.iiif.presentation.v3.utils.json;

import java.io.IOException;

/**
 * A plain main-method benchmark that reads the large manifest with avaje. It has no JMH runtime, and it is built into its
 * own native image, so that image contains only the avaje read path. See {@link NativeTimer} for the timing loop.
 */
public final class AvajeNativeBenchmark {

    /**
     * Prevents instantiation of this benchmark.
     */
    private AvajeNativeBenchmark() {
    }

    /**
     * Runs the benchmark.
     *
     * @param aArgs An optional iteration count
     * @throws IOException If the benchmark input cannot be read
     */
    public static void main(final String[] aArgs) throws IOException {
        NativeTimer.run("avaje", aArgs, BenchmarkOps::avajeRead);
    }
}
