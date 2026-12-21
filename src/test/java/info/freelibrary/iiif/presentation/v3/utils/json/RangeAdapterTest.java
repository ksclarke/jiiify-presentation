package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;


import info.freelibrary.iiif.presentation.v3.Range;

import io.avaje.jsonb.Jsonb;

/**
 * Tests the avaje range adapter's round trips.
 */
public class RangeAdapterTest {

    /** The ID of the range used in the tests. */
    private static final String RANGE_ID = "https://example.org/range/1";

    /** The ID of a nested range. */
    private static final String NESTED_ID = "https://example.org/range/2";

    /** The ID of a canvas that the range refers to. */
    private static final String CANVAS_ID = "https://example.org/canvas/1";

    /** The ID of a specific resource that the range refers to. */
    private static final String SOURCE_ID = "https://example.org/canvas/2";

    /** The JSON fragment that opens an object with an ID. */
    private static final String ID_OPEN = "{\"id\":\"";

    /** The JSON fragment that opens a range's items array. */
    private static final String ITEMS_OPEN = ",\"items\":[";

    /** The JSON fragment that closes an array and an object. */
    private static final String CLOSE_ARRAY_OBJECT = "]}";

    /** The JSON fragment that opens a range with an ID and a type. */
    private static final String RANGE_OPEN = ID_OPEN + RANGE_ID + "\",\"type\":\"Range\",";

    /** The label of the top range. */
    private static final String TOP_LABEL = "\"label\":{\"en\":[\"Top\"]}";

    /** The JSON fragment that opens a canvas reference item. */
    private static final String CANVAS_ITEM = ID_OPEN + CANVAS_ID + "\",\"type\":\"Canvas\"}";

    /** The message that a range without an ID reports. */
    private static final String ID_REQUIRED = "A range requires an ID";

    /** The message fragment that an unknown item type reports. */
    private static final String UNKNOWN_ITEM = "Unknown range item type";

    /** The message fragment that an unknown behavior reports. */
    private static final String BEHAVIOR_MESSAGE = "Unknown behavior";

    /**
     * Checks that a range with nested ranges and canvas references round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testNestedRangeParity() throws Exception {
        final String json = RANGE_OPEN + TOP_LABEL + ITEMS_OPEN + CANVAS_ITEM + "," + ID_OPEN + NESTED_ID
                + "\",\"type\":\"Range\",\"label\":{\"en\":[\"Nested\"]}" + ITEMS_OPEN + CANVAS_ITEM
                + CLOSE_ARRAY_OBJECT + CLOSE_ARRAY_OBJECT;

        assertRoundTrip(json);
    }

    /**
     * Checks that a range with a specific resource item round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testSpecificResourceItemParity() throws Exception {
        final String json = RANGE_OPEN + TOP_LABEL + ITEMS_OPEN + ID_OPEN + "https://example.org/resource/1\","
                + "\"type\":\"SpecificResource\",\"source\":\"" + SOURCE_ID + "\",\"selector\":{\"type\":"
                + "\"FragmentSelector\",\"value\":\"xywh=0,0,10,10\"}}" + CLOSE_ARRAY_OBJECT;
        final String selectorType = "\"type\":\"FragmentSelector\",";

        // A fragment selector is written with the media fragments specification it conforms to
        assertRoundTrip(json, json.replace(selectorType,
                selectorType + "\"conformsTo\":\"http://www.w3.org/TR/media-frags/\","));
    }

    /**
     * Checks that a range with a viewing direction, a behavior and nested ranges keeps its metadata.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testDirectionAndBehaviorParity() throws Exception {
        final String json = RANGE_OPEN + TOP_LABEL + ",\"viewingDirection\":\"right-to-left\","
                + "\"behavior\":[\"sequence\"],\"items\":[" + CANVAS_ITEM + CLOSE_ARRAY_OBJECT;

        assertRoundTrip(json);
    }

    /**
     * Checks that a range without a label is accepted, since the public constructor allows one.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testRangeWithoutLabelParity() throws Exception {
        assertRoundTrip(ID_OPEN + RANGE_ID + "\",\"type\":\"Range\",\"items\":[" + CANVAS_ITEM + CLOSE_ARRAY_OBJECT);
    }

    /**
     * Checks that a range without an ID is rejected with a clear message.
     */
    @Test
    public void testMissingIdIsRejected() {
        try {
            roundTrip("{\"type\":\"Range\"," + TOP_LABEL + "}");
            fail("A range without an ID should be rejected");
        } catch (final IllegalArgumentException details) {
            assertEquals(ID_REQUIRED, details.getMessage());
        }
    }

    /**
     * Checks that an item with an unknown type is rejected.
     */
    @Test
    public void testUnknownItemTypeIsRejected() {
        try {
            roundTrip(RANGE_OPEN + TOP_LABEL + ITEMS_OPEN + ID_OPEN + "https://example.org/x\",\"type\":\"Bogus\"}"
                    + CLOSE_ARRAY_OBJECT);
            fail("A range item with an unknown type should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains(UNKNOWN_ITEM));
        }
    }

    /**
     * Checks that a range with a behavior that no range recognises is rejected.
     */
    @Test
    public void testUnknownBehaviorIsRejected() {
        try {
            roundTrip(RANGE_OPEN + TOP_LABEL + ",\"behavior\":[\"no-such-behavior\"],\"items\":[" + CANVAS_ITEM
                    + CLOSE_ARRAY_OBJECT);
            fail("A range with an unknown behavior should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains(BEHAVIOR_MESSAGE));
        }
    }

    /**
     * Asserts that a range read and written by avaje is the same JSON as the input.
     *
     * @param aJson The range JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        assertRoundTrip(aJson, aJson);
    }

    /**
     * Asserts that a range read and written by avaje gives the expected JSON, for input the library normalizes.
     *
     * @param aJson The range JSON
     * @param aExpected The JSON expected back
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson, final String aExpected) throws Exception {
        assertEquals(TestJson.readTree(aExpected), TestJson.readTree(roundTrip(aJson)));
    }

    /**
     * Reads and writes a range through the avaje configuration.
     *
     * @param aJson The range JSON
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Range.class).toJson(jsonb.type(Range.class).fromJson(aJson));
    }
}
