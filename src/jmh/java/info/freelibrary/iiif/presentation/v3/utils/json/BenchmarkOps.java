package info.freelibrary.iiif.presentation.v3.utils.json;

import java.io.StringWriter;

import io.avaje.jsonb.Jsonb;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.Manifest;

/**
 * The operations that the benchmarks time: reading, writing and tree building with avaje, plus floors for the raw
 * parsing and writing costs.
 */
final class BenchmarkOps {

    /** The avaje configuration used by the benchmarks. */
    private static final Jsonb AVAJE = IIIFJsonb.standard();

    /**
     * Prevents instantiation of this helper.
     */
    private BenchmarkOps() {
    }

    /**
     * Reads a manifest with avaje.
     *
     * @param aJson The manifest JSON
     * @return The manifest
     */
    static Manifest avajeRead(final String aJson) {
        return AVAJE.type(Manifest.class).fromJson(aJson);
    }

    /**
     * Writes a manifest with avaje.
     *
     * @param aManifest The manifest
     * @return The JSON text
     */
    static String avajeWrite(final Manifest aManifest) {
        return AVAJE.type(Manifest.class).toJson(aManifest);
    }

    /**
     * Parses a document into an avaje tree (the tree the adapters read from).
     *
     * @param aJson The JSON text
     * @return The tree
     */
    static Object avajeTree(final String aJson) {
        return JsonTrees.parse(aJson);
    }

    /**
     * Tokenizes a document with avaje without building anything, as a floor for the raw parsing cost.
     *
     * @param aJson The JSON text
     */
    static void avajeSkip(final String aJson) {
        try (JsonReader reader = AVAJE.reader(aJson)) {
            reader.skipValue();
        }
    }

    /**
     * Writes a document with the avaje writer, as a floor for the raw writing cost.
     *
     * @param aJson The JSON text
     * @return The number of characters written
     */
    static int avajeWriteTree(final String aJson) {
        final StringWriter output = new StringWriter();

        try (JsonWriter writer = AVAJE.writer(output)) {
            JsonTrees.write(writer, JsonTrees.parse(aJson));
        }

        return output.getBuffer().length();
    }
}
