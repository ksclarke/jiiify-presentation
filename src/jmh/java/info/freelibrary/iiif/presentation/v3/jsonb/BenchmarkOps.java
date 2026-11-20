package info.freelibrary.iiif.presentation.v3.jsonb;

import java.io.IOException;
import java.io.StringWriter;

import io.avaje.jsonb.Jsonb;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

/**
 * The operations that the benchmarks time. Each library gets the same read, write and tree-building operations, so the
 * numbers compare like with like.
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
     * Reads a manifest with Jackson.
     *
     * @param aJson The manifest JSON
     * @return The manifest
     */
    static Manifest jacksonRead(final String aJson) {
        return JSON.readValue(aJson, Manifest.class);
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
     * Writes a manifest with Jackson, compact.
     *
     * @param aManifest The manifest
     * @return The JSON text
     */
    static String jacksonWriteCompact(final Manifest aManifest) {
        try {
            return JSON.getWriter().writeValueAsString(aManifest);
        } catch (final IOException details) {
            throw new IllegalStateException(details);
        }
    }

    /**
     * Writes a manifest with Jackson, using the default indented output of the public API.
     *
     * @param aManifest The manifest
     * @return The JSON text
     * @throws IOException If the manifest cannot be written
     */
    static String jacksonWriteIndented(final Manifest aManifest) throws IOException {
        return JSON.writeValueAsString(aManifest);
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
     * Parses a document into a Jackson tree.
     *
     * @param aJson The JSON text
     * @return The tree
     * @throws IOException If the text cannot be parsed
     */
    static Object jacksonTree(final String aJson) throws IOException {
        return JSON.readTree(aJson);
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
