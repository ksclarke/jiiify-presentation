
package info.freelibrary.iiif.presentation.v3.content;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.properties.MediaType;

/**
 * Tests the {@code OtherContent}.
 */
public class OtherContentTest {

    /** A test ID. */
    private static final String ID = "https://example.org/content.json";

    /** A JSON object with one field. */
    private static final String KEY_VALUE = "{\"key\":\"value\"}";

    /** Another JSON object with one field. */
    private static final String KEY2_VALUE2 = "{\"key2\":\"value2\"}";

    /** A JSON string. */
    private static final String JSON_STRING = "\"https://example.org/x\"";

    /**
     * Tests that the format always returns application/json.
     */
    @Test
    public void testGetFormatAlwaysJson() {
        final OtherContent content = new OtherContent("{}");

        assertTrue(content.getFormat().isPresent());
        assertEquals(MediaType.APPLICATION_JSON, content.getFormat().get());
    }

    /**
     * Tests that the JSON is returned as compact text.
     */
    @Test
    public void testGetJsonIsCompact() {
        final OtherContent content = new OtherContent("{ \"key\" : \"value\" }");

        assertEquals(KEY_VALUE, content.getJSON());
        assertEquals(content.toJSON(), content.getJSON());
    }

    /**
     * Tests that the ID is correctly set and retrieved.
     */
    @Test
    public void testSetAndGetID() {
        assertEquals(ID, new OtherContent(idJson(ID)).getID());
    }

    /**
     * Tests that setJSON replaces the internal JSON representation.
     */
    @Test
    public void testSetJsonUpdatesInternalContent() {
        final OtherContent content = new OtherContent("{\"key1\":\"value1\"}");

        content.setJSON(KEY2_VALUE2);
        assertEquals(KEY2_VALUE2, content.getJSON());
    }

    /**
     * Tests that setJSON keeps the ID when the new JSON doesn't have one.
     */
    @Test
    public void testSetJsonKeepsIdWhenAbsent() {
        final OtherContent content = new OtherContent(idJson(ID));

        content.setJSON(KEY_VALUE);
        assertEquals(ID, content.getID());
    }

    /**
     * Tests that the type is correctly extracted from the JSON.
     */
    @Test
    public void testTypeExtractionFromJson() {
        final OtherContent content = new OtherContent("{\"type\":\"ExampleType\"}");

        assertTrue(content.getType().isPresent());
        assertEquals("ExampleType", content.getType().get());
    }

    /**
     * Tests that content created from JSON text reads its ID and type, and writes the same JSON back.
     */
    @Test
    public void testJsonTextRoundTrip() {
        final String json = "{\"id\":\"https://example.org/other.json\",\"type\":\"Other\",\"note\":\"ä\"}";
        final OtherContent content = new OtherContent(json);

        assertEquals("https://example.org/other.json", content.getID());
        assertEquals("Other", content.getType().get());
        assertEquals(json, content.toJSON());
    }

    /**
     * Tests that values are kept as written: nulls, empty values and the form of numbers.
     */
    @Test
    public void testValuesAreKept() {
        final String json = "{\"a\":1.0,\"b\":[1,2.50,true,null,{},[]],\"c\":12345678901234,\"d\":null}";

        assertEquals(json, new OtherContent(json).toJSON());
    }

    /**
     * Tests that JSON that isn't an object, such as a bare string, is kept.
     */
    @Test
    public void testNonObjectJson() {
        assertEquals(JSON_STRING, new OtherContent(JSON_STRING).toJSON());
    }

    /**
     * Tests that invalid JSON text is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public void testInvalidJsonTextIsRejected() {
        new OtherContent("{not json");
    }

    /**
     * Builds a JSON object with just an ID.
     *
     * @param aID An ID
     * @return The JSON object
     */
    private static String idJson(final String aID) {
        return "{\"id\":\"" + aID + "\"}";
    }
}
