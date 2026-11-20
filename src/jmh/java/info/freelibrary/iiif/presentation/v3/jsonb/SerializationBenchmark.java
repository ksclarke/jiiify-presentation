package info.freelibrary.iiif.presentation.v3.jsonb;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import info.freelibrary.iiif.presentation.v3.Manifest;

/**
 * Compares avaje-jsonb with Jackson on reading, writing and tree building. Two datasets are used: the cookbook manifests
 * (many small documents) and one large synthetic manifest (one document with 1,000 canvases).
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Fork(value = 1)
@Warmup(iterations = 3, time = 2)
@Measurement(iterations = 5, time = 2)
@State(Scope.Benchmark)
public class SerializationBenchmark {

    /** The dataset: the cookbook manifests or the large manifest. */
    @Param({ "cookbook", "large" })
    public String myDataset;

    /** The cookbook manifest texts, as read by both libraries. */
    private String[] myTexts;

    /** The manifests read from the texts, for the write benchmarks. */
    private Manifest[] myManifests;

    /** The large manifest text. */
    private String myLargeText;

    /** The large manifest read from its text, for the write benchmarks. */
    private Manifest myLargeManifest;

    /**
     * Loads the datasets once per trial.
     *
     * @throws IOException If the benchmark inputs cannot be read
     */
    @Setup(Level.Trial)
    public void setUp() throws IOException {
        myTexts = BenchmarkCorpus.cookbookManifests();
        myLargeText = BenchmarkCorpus.largeManifest();
        myManifests = new Manifest[myTexts.length];

        for (int index = 0; index < myTexts.length; index++) {
            myManifests[index] = BenchmarkOps.avajeRead(myTexts[index]);
        }

        myLargeManifest = BenchmarkOps.avajeRead(myLargeText);
    }

    /**
     * Reads the dataset with Jackson.
     */
    @Benchmark
    public void jacksonRead() {
        for (final String text : texts()) {
            BenchmarkOps.jacksonRead(text);
        }
    }

    /**
     * Reads the dataset with avaje.
     */
    @Benchmark
    public void avajeRead() {
        for (final String text : texts()) {
            BenchmarkOps.avajeRead(text);
        }
    }

    /**
     * Writes the dataset with Jackson, compact output.
     */
    @Benchmark
    public void jacksonWriteCompact() {
        for (final Manifest manifest : manifests()) {
            BenchmarkOps.jacksonWriteCompact(manifest);
        }
    }

    /**
     * Writes the dataset with Jackson, using the default indented output of the public API.
     *
     * @throws IOException If a manifest cannot be written
     */
    @Benchmark
    public void jacksonWriteIndented() throws IOException {
        for (final Manifest manifest : manifests()) {
            BenchmarkOps.jacksonWriteIndented(manifest);
        }
    }

    /**
     * Writes the dataset with avaje.
     */
    @Benchmark
    public void avajeWrite() {
        for (final Manifest manifest : manifests()) {
            BenchmarkOps.avajeWrite(manifest);
        }
    }

    /**
     * Builds a Jackson tree for each document in the dataset.
     *
     * @throws IOException If a document cannot be parsed
     */
    @Benchmark
    public void jacksonTree() throws IOException {
        for (final String text : texts()) {
            BenchmarkOps.jacksonTree(text);
        }
    }

    /**
     * Builds an avaje tree for each document in the dataset, which is the cost the tree-first readers pay.
     */
    @Benchmark
    public void avajeTree() {
        for (final String text : texts()) {
            BenchmarkOps.avajeTree(text);
        }
    }

    /**
     * Tokenizes each document with avaje without building anything, as the floor for raw parsing.
     */
    @Benchmark
    public void avajeTokenFloor() {
        for (final String text : texts()) {
            BenchmarkOps.avajeSkip(text);
        }
    }

    /**
     * Returns the texts of the selected dataset.
     *
     * @return The JSON texts
     */
    private String[] texts() {
        return "large".equals(myDataset) ? new String[] { myLargeText } : myTexts;
    }

    /**
     * Returns the manifests of the selected dataset.
     *
     * @return The manifests
     */
    private Manifest[] manifests() {
        return "large".equals(myDataset) ? new Manifest[] { myLargeManifest } : myManifests;
    }
}
