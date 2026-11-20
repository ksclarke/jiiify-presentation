package info.freelibrary.iiif.presentation.v3.jsonb;

import java.io.IOException;

/**
 * A plain main-method benchmark that reads the large manifest with Jackson. It has no JMH runtime, and it is built into
 * its own native image, so that image contains only the Jackson read path. See {@link NativeTimer} for the timing loop.
 */
public final class JacksonNativeBenchmark {

    /**
     * Prevents instantiation of this benchmark.
     */
    private JacksonNativeBenchmark() {
    }

    /**
     * Runs the benchmark.
     *
     * @param aArgs An optional iteration count
     * @throws IOException If the benchmark input cannot be read
     */
    public static void main(final String[] aArgs) throws IOException {
        NativeTimer.run("jackson", aArgs, BenchmarkOps::jacksonRead);
    }
}
