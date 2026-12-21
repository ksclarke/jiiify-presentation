package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;


import info.freelibrary.iiif.presentation.v3.Collection;

import io.avaje.jsonb.Jsonb;

/**
 * Tests the avaje collection adapter's round trips.
 */
public class CollectionAdapterTest {

    /** The ID of the collection used in the tests. */
    private static final String COLLECTION_ID = "https://example.org/collection/1";

    /** The ID of a manifest in the collection. */
    private static final String MANIFEST_ID = "https://example.org/manifest/1";

    /** The ID of a sub-collection in the collection. */
    private static final String SUB_ID = "https://example.org/collection/2";

    /** The JSON key of a resource's ID. */
    private static final String ID_KEY = "{\"id\":\"";

    /** The JSON fragment that closes an ID and opens the type of a collection. */
    private static final String TYPE_COLLECTION = "\",\"type\":\"Collection\",";

    /** The opening of a collection with an ID and a type. */
    private static final String COLLECTION_OPEN = ID_KEY + COLLECTION_ID + TYPE_COLLECTION;

    /** The JSON key of a collection's context. */
    private static final String CONTEXT = "@context";

    /** The IIIF Presentation 3 context. */
    private static final String PRESENTATION_CONTEXT = "http://iiif.io/api/presentation/3/context.json";

    /** The label that every collection in the tests uses. */
    private static final String LABEL = "\"label\":{\"en\":[\"Test collection\"]}";

    /** The JSON fragment that opens the items array. */
    private static final String ITEMS_OPEN = ",\"items\":[";

    /** The JSON fragment that closes an array and its enclosing object. */
    private static final String CLOSE_BOTH = "]}";

    /** A manifest item, with a label, a thumbnail without a guessable format and a navigation date. */
    private static final String MANIFEST_ITEM = ID_KEY + MANIFEST_ID + "\",\"type\":\"Manifest\","
            + "\"label\":{\"en\":[\"A manifest\"]},\"thumbnail\":[{\"id\":\"https://example.org/thumb/1\","
            + "\"type\":\"Image\"}],\"navDate\":\"2020-01-01T00:00:00Z\"}";

    /** A sub-collection item with no label. */
    private static final String SUB_ITEM = ID_KEY + SUB_ID + "\",\"type\":\"Collection\"}";

    /** The opening of a JSON object, with its presentation context field. */
    private static final String CONTEXT_FIELD = "{\"" + CONTEXT + "\":\"" + PRESENTATION_CONTEXT + "\",";

    /** A minimal collection, with a single string context. */
    private static final String MINIMAL_JSON = CONTEXT_FIELD + "\"id\":\"" + COLLECTION_ID + TYPE_COLLECTION + LABEL
            + ",\"items\":[]}";

    /** A collection whose items mix a manifest with a label, and a sub-collection without one. */
    private static final String MIXED_JSON = COLLECTION_OPEN + LABEL + ITEMS_OPEN + MANIFEST_ITEM + "," + SUB_ITEM
            + CLOSE_BOTH;

    /** A collection with no label, which is required. */
    private static final String NO_LABEL_JSON = ID_KEY + COLLECTION_ID + "\",\"type\":\"Collection\",\"items\":[]}";

    /** A collection with an item of an unknown type. */
    private static final String BAD_ITEM_JSON = COLLECTION_OPEN + LABEL + ITEMS_OPEN
            + ID_KEY + MANIFEST_ID + "\",\"type\":\"Canvas\"}" + CLOSE_BOTH;

    /** The message that a collection with no label reports. */
    private static final String LABEL_REQUIRED = "A collection requires a label";

    /** The message fragment that an item of an unknown type reports. */
    private static final String UNKNOWN_ITEM = "Unknown collection item type";

    /**
     * Checks that a minimal collection, with a single string context, round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testMinimalCollectionParity() throws Exception {
        assertRoundTrip(MINIMAL_JSON, MINIMAL_JSON.replace(",\"items\":[]", ""));
    }

    /**
     * Checks that a collection keeps its single context as a string.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testSingleContextIsAString() throws Exception {
        final JsonTree output = TestJson.readTree(roundTrip(MINIMAL_JSON, IIIFJsonb.standard()));

        assertEquals(PRESENTATION_CONTEXT, output.get(CONTEXT).asText());
    }

    /**
     * Checks that a collection with a manifest item, a thumbnail and a navigation date, and a sub-collection item
     * without a label, round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testMixedItemsParity() throws Exception {
        assertRoundTrip(MIXED_JSON, withContext(MIXED_JSON));
    }

    /**
     * Checks that a collection without a label is rejected with a clear message.
     */
    @Test
    public void testMissingLabelIsRejected() {
        try {
            roundTrip(NO_LABEL_JSON, IIIFJsonb.standard());
            fail("A collection without a label should be rejected");
        } catch (final IllegalArgumentException details) {
            assertEquals(LABEL_REQUIRED, details.getMessage());
        }
    }

    /**
     * Checks that a collection item with an unknown type is rejected.
     */
    @Test
    public void testUnknownItemTypeIsRejected() {
        try {
            roundTrip(BAD_ITEM_JSON, IIIFJsonb.standard());
            fail("A collection item with an unknown type should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains(UNKNOWN_ITEM));
        }
    }

    /**
     * Asserts that a collection read and written by avaje is the same JSON as the input.
     *
     * @param aJson The collection JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        assertRoundTrip(aJson, aJson);
    }

    /**
     * Asserts that a collection read and written by avaje gives the expected JSON, for input the library normalizes.
     *
     * @param aJson The collection JSON
     * @param aExpected The JSON expected back
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson, final String aExpected) throws Exception {
        assertEquals(TestJson.readTree(aExpected), TestJson.readTree(roundTrip(aJson, IIIFJsonb.standard())));
    }

    /**
     * Reads and writes a collection through the avaje configuration.
     *
     * @param aJson The collection JSON
     * @param aJsonb The avaje configuration
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson, final Jsonb aJsonb) {
        return aJsonb.type(Collection.class).toJson(aJsonb.type(Collection.class).fromJson(aJson));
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
