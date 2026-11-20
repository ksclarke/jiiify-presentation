package info.freelibrary.iiif.presentation.v3.jsonb;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

/**
 * The benchmark inputs. {@link #main} prepares them once on the JVM, using Jackson to check that both libraries read
 * each input. The loaders used by the benchmarks only read files, so the native benchmark doesn't need Jackson at run
 * time.
 */
final class BenchmarkCorpus {

    /** The cookbook fixtures. */
    static final Path COOKBOOK = Path.of("src/test/resources/cookbook");

    /** The directory for prepared benchmark inputs. */
    static final Path OUTPUT = Path.of("target/jmh");

    /** The list of cookbook manifest files that both libraries read. */
    static final Path MANIFEST_LIST = OUTPUT.resolve("cookbook-manifests.txt");

    /** The synthetic large manifest. */
    static final Path LARGE_MANIFEST = OUTPUT.resolve("large-manifest.json");

    /** The number of canvases in the large manifest. */
    static final int LARGE_CANVAS_COUNT = 1000;

    /** The fewest cookbook manifests that the corpus must contain, so a broken setup can't pass silently. */
    private static final int MIN_MANIFESTS = 70;

    /** The fixture whose root ID has a trailing space, which the public ID check rejects. */
    private static final String TRAILING_SPACE_FIXTURE = "0229-behavior-ranges";

    /** The JSON key for a resource type. */
    private static final String TYPE = "type";

    /** The JSON key for an ID. */
    private static final String ID = "id";

    /** The JSON key for an item list. */
    private static final String ITEMS = "items";

    /** The type value of a manifest. */
    private static final String MANIFEST = "Manifest";

    /** The type value of a canvas. */
    private static final String CANVAS = "Canvas";

    /** The JSON keys that the large manifest leaves out, because they refer to canvases it doesn't contain. */
    private static final String[] OMITTED = { "structures", "start" };

    /**
     * Prevents instantiation of this helper.
     */
    private BenchmarkCorpus() {
    }

    /**
     * Prepares the benchmark inputs under {@code target/jmh}.
     *
     * @param aArgs Unused
     * @throws IOException If a fixture cannot be read or an input cannot be written
     */
    public static void main(final String[] aArgs) throws IOException {
        Files.createDirectories(OUTPUT);

        final List<String> manifests = new ArrayList<>();
        final List<JsonNode> canvases = new ArrayList<>();
        JsonNode template = null;

        try (Stream<Path> paths = Files.walk(COOKBOOK)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).sorted().toList()) {
                final String text = Files.readString(path);
                final JsonNode root = JSON.readTree(text);

                if (!MANIFEST.equals(root.path(TYPE).asText()) || path.toString().contains(TRAILING_SPACE_FIXTURE)) {
                    continue;
                }

                if (!bothLibrariesRead(text)) {
                    continue;
                }

                manifests.add(path.toString());

                if (template == null) {
                    template = root;
                }

                for (final JsonNode item : root.path(ITEMS)) {
                    if (CANVAS.equals(item.path(TYPE).asText())) {
                        canvases.add(item);
                    }
                }
            }
        }

        if (manifests.size() < MIN_MANIFESTS || canvases.isEmpty()) {
            throw new IllegalStateException("Too few cookbook manifests were usable: " + manifests.size());
        }

        Files.write(MANIFEST_LIST, manifests);
        Files.writeString(LARGE_MANIFEST, JSON.writeValueAsString(largeManifest(template, canvases)));

        System.out.println("Cookbook manifests: " + manifests.size() + ", canvases available: " + canvases.size());
        System.out.println("Wrote " + MANIFEST_LIST + " and " + LARGE_MANIFEST);
    }

    /**
     * Reads the cookbook manifests that both libraries accept, for the benchmark list.
     *
     * @return The manifest JSON texts
     * @throws IOException If the list or a manifest cannot be read
     */
    static String[] cookbookManifests() throws IOException {
        final List<String> texts = new ArrayList<>();

        for (final String line : Files.readAllLines(MANIFEST_LIST)) {
            texts.add(Files.readString(Path.of(line)));
        }

        return texts.toArray(new String[0]);
    }

    /**
     * Reads the synthetic large manifest.
     *
     * @return The manifest JSON text
     * @throws IOException If the manifest cannot be read
     */
    static String largeManifest() throws IOException {
        return Files.readString(LARGE_MANIFEST);
    }

    /**
     * Checks that both libraries read a manifest.
     *
     * @param aJson A manifest JSON text
     * @return True if Jackson and avaje both read it
     */
    private static boolean bothLibrariesRead(final String aJson) {
        try {
            JSON.readValue(aJson, Manifest.class);
            BenchmarkOps.avajeRead(aJson);
            return true;
        } catch (final RuntimeException details) {
            return false;
        }
    }

    /**
     * Builds the large manifest by repeating the cookbook canvases with unique IDs.
     *
     * @param aTemplate The manifest whose metadata is copied
     * @param aCanvases The cookbook canvases to repeat
     * @return The large manifest
     */
    private static ObjectNode largeManifest(final JsonNode aTemplate, final List<JsonNode> aCanvases) {
        final ObjectNode large = ((ObjectNode) aTemplate).deepCopy();
        final ArrayNode items = JSON.createArrayNode();

        for (final String key : OMITTED) {
            large.remove(key);
        }

        for (int index = 0; index < LARGE_CANVAS_COUNT; index++) {
            final ObjectNode canvas = ((ObjectNode) aCanvases.get(index % aCanvases.size())).deepCopy();

            canvas.put(ID, canvas.path(ID).asText() + "-" + index);
            items.add(canvas);
        }

        large.set(ITEMS, items);

        return large;
    }
}
