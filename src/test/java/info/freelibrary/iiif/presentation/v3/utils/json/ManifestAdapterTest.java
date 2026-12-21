package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;


import info.freelibrary.iiif.presentation.v3.Manifest;

import io.avaje.jsonb.Jsonb;

/**
 * Tests the avaje manifest adapter's round trips.
 */
public class ManifestAdapterTest {

    /** The ID of the manifest used in the tests. */
    private static final String MANIFEST_ID = "https://example.org/manifest/1";

    /** The ID of a canvas in the manifest. */
    private static final String CANVAS_ID = "https://example.org/canvas/1";

    /** The JSON key of a resource's ID. */
    private static final String ID_KEY = "{\"id\":\"";

    /** The JSON fragment that closes an ID and opens the type of a manifest. */
    private static final String TYPE_MANIFEST = "\",\"type\":\"Manifest\",";

    /** The opening of a manifest with an ID and a type. */
    private static final String MANIFEST_OPEN = ID_KEY + MANIFEST_ID + TYPE_MANIFEST;

    /** The JSON fragment that opens the items array. */
    private static final String ITEMS_OPEN = ",\"items\":[";

    /** The JSON fragment that closes an object and its enclosing object. */
    private static final String CLOSE_BOTH = "]}";

    /** The label that every manifest in the tests uses. */
    private static final String LABEL = "\"label\":{\"en\":[\"Test manifest\"]}";

    /** A canvas with no items, used to fill the manifest's items list. */
    private static final String CANVAS = ID_KEY + CANVAS_ID + "\",\"type\":\"Canvas\",\"width\":10,"
            + "\"height\":10,\"items\":[]}";

    /** The ID of the start canvas. */
    private static final String START_ID = "https://example.org/canvas/start";

    /** The ID of the specific resource used as a start. */
    private static final String START_SOURCE = "https://example.org/canvas/2";

    /** The value of the start's fragment selector. */
    private static final String FRAGMENT = "xywh=0,0,10,10";

    /** The JSON key of the manifest's contexts. */
    private static final String CONTEXT = "@context";

    /** The IIIF Presentation 3 context. */
    private static final String PRESENTATION_CONTEXT = "http://iiif.io/api/presentation/3/context.json";

    /** The opening of a JSON object, with its presentation context field. */
    private static final String CONTEXT_FIELD = "{\"" + CONTEXT + "\":\"" + PRESENTATION_CONTEXT + "\",";

    /** A minimal manifest, with a canvas and a single string context. */
    private static final String MINIMAL_JSON = CONTEXT_FIELD + "\"id\":\"" + MANIFEST_ID + TYPE_MANIFEST + LABEL
            + ITEMS_OPEN + CANVAS + CLOSE_BOTH;

    /** A manifest with a start, and a viewing direction. */
    private static final String START_JSON = MANIFEST_OPEN + LABEL + ",\"viewingDirection\":\"right-to-left\","
            + "\"start\":{\"id\":\"" + START_ID + "\",\"type\":\"Canvas\"}" + ITEMS_OPEN + CANVAS + CLOSE_BOTH;

    /** A manifest whose start is a specific resource with a fragment selector. */
    private static final String SPECIFIC_START_JSON = MANIFEST_OPEN + LABEL + ",\"start\":{\"id\":\"" + START_ID
            + "\",\"type\":\"SpecificResource\",\"source\":\"" + START_SOURCE + "\",\"selector\":{\"type\":"
            + "\"FragmentSelector\",\"value\":\"" + FRAGMENT + "\"}}" + ITEMS_OPEN + CANVAS + CLOSE_BOTH;

    /** The type of a fragment selector. */
    private static final String FRAGMENT_SELECTOR_TYPE = "\"type\":\"FragmentSelector\",";

    /** The media fragments specification a fragment selector is written as conforming to. */
    private static final String CONFORMS_TO = "\"conformsTo\":\"http://www.w3.org/TR/media-frags/\",";

    /** A manifest with a range. */
    private static final String STRUCTURES_JSON = MANIFEST_OPEN + LABEL + ITEMS_OPEN + CANVAS + "],"
            + "\"structures\":[{\"id\":\"https://example.org/range/1\",\"type\":\"Range\",\"label\":{\"en\":[\"Top\"]},"
            + "\"items\":[{\"id\":\"" + CANVAS_ID + "\",\"type\":\"Canvas\"}]}]}";

    /** A manifest with a label, which is required. */
    private static final String NO_LABEL_JSON = MANIFEST_OPEN + "\"items\":[]}";

    /** A manifest with a behavior that only a manifest may not use. */
    private static final String BAD_BEHAVIOR_JSON = MANIFEST_OPEN + LABEL + ",\"behavior\":[\"no-nav\"],"
            + "\"items\":[" + CANVAS + CLOSE_BOTH;

    /** The message that a manifest with no label reports. */
    private static final String LABEL_REQUIRED = "A manifest requires a label";

    /** A fragment of the message that a canvas-only behavior reports. */
    private static final String BEHAVIOR_MESSAGE = "behavior";

    /**
     * Checks that a minimal manifest, with a single string context, round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testMinimalManifestParity() throws Exception {
        assertRoundTrip(MINIMAL_JSON);
    }

    /**
     * Checks that a manifest keeps its single context as a string.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testSingleContextIsAString() throws Exception {
        final JsonTree output = TestJson.readTree(roundTrip(MINIMAL_JSON, IIIFJsonb.standard()));

        assertEquals(PRESENTATION_CONTEXT, output.get(CONTEXT).asText());
    }

    /**
     * Checks that a manifest with a canvas start and a viewing direction round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testCanvasStartAndDirectionParity() throws Exception {
        assertRoundTrip(START_JSON, withContext(START_JSON));
    }

    /**
     * Checks that a specific resource start with a selector round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testSpecificResourceStartParity() throws Exception {
        // A fragment selector is written with the media fragments specification it conforms to
        assertRoundTrip(SPECIFIC_START_JSON, withContext(SPECIFIC_START_JSON).replace(FRAGMENT_SELECTOR_TYPE,
                FRAGMENT_SELECTOR_TYPE + CONFORMS_TO));
    }

    /**
     * Checks that a manifest's ranges round-trip.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testStructuresParity() throws Exception {
        assertRoundTrip(STRUCTURES_JSON, withContext(STRUCTURES_JSON));
    }

    /**
     * Checks that a manifest without a label is rejected with a clear message.
     */
    @Test
    public void testMissingLabelIsRejected() {
        try {
            roundTrip(NO_LABEL_JSON, IIIFJsonb.standard());
            fail("A manifest without a label should be rejected");
        } catch (final IllegalArgumentException details) {
            assertEquals(LABEL_REQUIRED, details.getMessage());
        }
    }

    /**
     * Checks that a manifest with a behavior that a manifest may not use is rejected.
     */
    @Test
    public void testWrongBehaviorIsRejected() {
        try {
            roundTrip(BAD_BEHAVIOR_JSON, IIIFJsonb.standard());
            fail("A manifest with a canvas-only behavior should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains(BEHAVIOR_MESSAGE));
        }
    }

    /**
     * Asserts that a manifest read and written by avaje is the same JSON as the input.
     *
     * @param aJson The manifest JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        assertRoundTrip(aJson, aJson);
    }

    /**
     * Asserts that a manifest read and written by avaje gives the expected JSON, for input the library normalizes.
     *
     * @param aJson The manifest JSON
     * @param aExpected The JSON expected back
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson, final String aExpected) throws Exception {
        assertEquals(TestJson.readTree(aExpected), TestJson.readTree(roundTrip(aJson, IIIFJsonb.standard())));
    }

    /**
     * Reads and writes a manifest through the avaje configuration.
     *
     * @param aJson The manifest JSON
     * @param aJsonb The avaje configuration
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson, final Jsonb aJsonb) {
        return aJsonb.type(Manifest.class).toJson(aJsonb.type(Manifest.class).fromJson(aJson));
    }

    /**
     * Adds the presentation context a top-level resource is written with to JSON that has none.
     *
     * @param aJson A resource's JSON, without a context
     * @return The JSON with the context
     */
    private static String withContext(final String aJson) {
        return CONTEXT_FIELD + aJson.substring(1);
    }
}
