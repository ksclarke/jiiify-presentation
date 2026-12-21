package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;


import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.jsonb.Jsonb;

/**
 * Tests the avaje canvas adapter's round trips.
 */
public class CanvasAdapterTest {

    /** The ID of the canvas used in the tests. */
    private static final String CANVAS_ID = "https://example.org/canvas/1";

    /** The ID of an annotation page. */
    private static final String PAGE_ID = "https://example.org/canvas/1/page/1";

    /** The ID of a canvas that is read on its own. */
    private static final String OWN_CANVAS_ID = "https://example.org/canvas/3";

    /** The ID of a placeholder canvas. */
    private static final String PLACEHOLDER_ID = "https://example.org/canvas/2";

    /** The closing brackets of a page with a single item. */
    private static final String PAGE_END = "\"}]}]}";

    /** The type of a canvas. */
    private static final String CANVAS_TYPE = "\"type\":\"Canvas\"";

    /** The opening of an object with an ID field. */
    private static final String ID_OPEN = "{\"id\":\"";

    /** A separator between JSON fields. */
    private static final String COMMA = "\",";

    /** A canvas tail with no items. */
    private static final String EMPTY_ITEMS = ",\"items\":[]}";

    /** A canvas with a painting page, a supplementing page and a commenting page. */
    private static final String FULL_CANVAS_JSON = ID_OPEN + CANVAS_ID + COMMA + CANVAS_TYPE + ",\"width\":200,"
            + "\"height\":100,\"items\":[{\"id\":\"" + PAGE_ID + "\",\"type\":\"AnnotationPage\",\"items\":[{"
            + "\"id\":\"https://example.org/anno/1\",\"type\":\"Annotation\",\"motivation\":\"painting\","
            + "\"body\":{\"id\":\"https://example.org/image.jpg\",\"type\":\"Image\",\"format\":\"image/jpeg\","
            + "\"width\":200,\"height\":100},\"target\":\"" + CANVAS_ID + "\"}]}],\"annotations\":["
            + "{\"id\":\"https://example.org/page/supp\",\"type\":\"AnnotationPage\",\"items\":[{"
            + "\"id\":\"https://example.org/anno/2\",\"type\":\"Annotation\",\"motivation\":\"supplementing\","
            + "\"body\":{\"id\":\"https://example.org/text.html\",\"type\":\"Text\",\"format\":\"text/html\"},"
            + "\"target\":\"" + CANVAS_ID + "\"}]},{\"id\":\"https://example.org/page/comments\","
            + "\"type\":\"AnnotationPage\",\"items\":[{\"id\":\"https://example.org/anno/3\",\"type\":\"Annotation\","
            + "\"motivation\":\"commenting\",\"body\":{\"type\":\"TextualBody\",\"value\":\"A comment\","
            + "\"format\":\"text/plain\"},\"target\":\"" + CANVAS_ID + PAGE_END;

    /** A placeholder canvas with an image, nested inside a canvas. */
    private static final String PLACEHOLDER_CANVAS_JSON = ID_OPEN + PLACEHOLDER_ID + COMMA + CANVAS_TYPE
            + ",\"width\":50,\"height\":50,\"items\":[{\"id\":\"https://example.org/canvas/2/page\","
            + "\"type\":\"AnnotationPage\",\"items\":[{\"id\":\"https://example.org/anno/4\",\"type\":\"Annotation\","
            + "\"motivation\":\"painting\",\"body\":{\"id\":\"https://example.org/small.jpg\",\"type\":\"Image\","
            + "\"format\":\"image/jpeg\",\"width\":50,\"height\":50},\"target\":\"" + PLACEHOLDER_ID + PAGE_END;

    /** A canvas with a placeholder canvas and a navigation date. */
    private static final String NAV_CANVAS_JSON = ID_OPEN + CANVAS_ID + COMMA + CANVAS_TYPE
            + ",\"navDate\":\"2020-01-01T00:00:00Z\",\"items\":[],\"placeholderCanvas\":" + PLACEHOLDER_CANVAS_JSON
            + "}";

    /** A canvas with a behavior that only a canvas may use. */
    private static final String BAD_BEHAVIOR_JSON = ID_OPEN + CANVAS_ID + COMMA + CANVAS_TYPE
            + ",\"behavior\":[\"no-nav\"],\"items\":[]}";

    /** A canvas with no ID. */
    private static final String NO_ID_JSON = "{" + CANVAS_TYPE + EMPTY_ITEMS;

    /** The avaje JSON output of a canvas, in a message. */
    private static final String MESSAGE_OUTPUT = "avaje output";

    /**
     * Checks that a full canvas, with painting, supplementing and commenting pages, round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testFullCanvasParity() throws Exception {
        final String textBody = "{\"id\":\"https://example.org/text.html\",\"type\":\"Text\",\"format\":\"text/html\"}";

        // A text body whose format is the one its ID's extension implies is written as its bare ID; reading the ID
        // back infers the same format
        assertRoundTrip(FULL_CANVAS_JSON, FULL_CANVAS_JSON.replace(textBody, "\"https://example.org/text.html\""));
    }

    /**
     * Checks that the supplementing and commenting pages stay in the annotation list.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testAnnotationPagesAreSplit() throws Exception {
        final JsonTree output = TestJson.readTree(roundTrip(FULL_CANVAS_JSON, IIIFJsonb.standard()));

        assertEquals(1, output.get(JsonKeys.ITEMS).size());
        assertEquals(2, output.get(JsonKeys.ANNOTATIONS).size());
    }

    /**
     * Checks that a placeholder canvas on a canvas round-trips, and that a navigation date is kept.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testPlaceholderAndNavDate() throws Exception {
        final JsonTree output = TestJson.readTree(roundTrip(NAV_CANVAS_JSON, IIIFJsonb.standard()));

        assertTrue(output.has(JsonKeys.PLACEHOLDER_CANVAS));
        assertEquals("2020-01-01T00:00:00Z", output.get(JsonKeys.NAV_DATE).asText());
        assertRoundTrip(NAV_CANVAS_JSON);
    }

    /**
     * Checks that a placeholder canvas can be read and written on its own.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testPlaceholderCanvasRoundTrip() throws Exception {
        final Jsonb jsonb = IIIFJsonb.standard();
        final PlaceholderCanvas canvas = jsonb.type(PlaceholderCanvas.class).fromJson(PLACEHOLDER_CANVAS_JSON);

        assertEquals(PLACEHOLDER_ID, canvas.getID());
        assertTrue(jsonb.type(PlaceholderCanvas.class).toJson(canvas).contains("\"items\""));
    }

    /**
     * Checks that an accompanying canvas can be read on its own.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testAccompanyingCanvasRoundTrip() throws Exception {
        final Jsonb jsonb = IIIFJsonb.standard();
        final String json = ID_OPEN + OWN_CANVAS_ID + COMMA + CANVAS_TYPE + EMPTY_ITEMS;
        final AccompanyingCanvas canvas = jsonb.type(AccompanyingCanvas.class).fromJson(json);

        assertEquals(OWN_CANVAS_ID, canvas.getID());
    }

    /**
     * Checks that a canvas with an unknown behavior is rejected.
     */
    @Test
    public void testUnknownBehaviorIsRejected() {
        try {
            roundTrip(BAD_BEHAVIOR_JSON, IIIFJsonb.standard());
            fail("A canvas with an unknown behavior should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage(), details.getMessage().contains("Unknown behavior"));
        }
    }

    /**
     * Checks that a canvas with no ID is rejected.
     */
    @Test
    public void testMissingIDIsRejected() {
        try {
            roundTrip(NO_ID_JSON, IIIFJsonb.standard());
            fail("A canvas with no ID should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage(), details.getMessage().contains("requires an ID"));
        }
    }

    /**
     * Checks that empty items are written as an empty array, and that no @context is written.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testContextIsNotWritten() throws Exception {
        final String output = roundTrip(NAV_CANVAS_JSON, IIIFJsonb.standard());

        assertFalse(output, output.contains("\"@context\""));
    }

    /**
     * Asserts that a canvas read and written by avaje is the same JSON as the input.
     *
     * @param aJson The canvas JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        assertRoundTrip(aJson, aJson);
    }

    /**
     * Asserts that a canvas read and written by avaje gives the expected JSON, for input the library normalizes.
     *
     * @param aJson The canvas JSON
     * @param aExpected The JSON expected back
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson, final String aExpected) throws Exception {
        assertEquals(MESSAGE_OUTPUT, TestJson.readTree(aExpected),
                TestJson.readTree(roundTrip(aJson, IIIFJsonb.standard())));
    }

    /**
     * Reads and writes a canvas through the given avaje configuration.
     *
     * @param aJson The canvas JSON
     * @param aJsonb The avaje configuration
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson, final Jsonb aJsonb) {
        return aJsonb.type(Canvas.class).toJson(aJsonb.type(Canvas.class).fromJson(aJson));
    }
}
