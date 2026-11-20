package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.StringWriter;

import org.junit.Test;

import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.utils.JSON;

/**
 * Tests the Jackson-free JSON tree used by the avaje adapters.
 */
public class JsonTreeTest {

    /** A document with nested values, non-ASCII text, escapes, numbers, booleans and null. */
    private static final String DOCUMENT = "{\"text\":\"Grüße \\\"quoted\\\" back\\\\slash\\nnew line\","
            + "\"numbers\":[1,-7,2.5,12345678901,123456789012345678901234567890],"
            + "\"flags\":[true,false],\"nothing\":null,\"nested\":{\"empty\":{},\"list\":[]}}";

    /** The name of the numbers field. */
    private static final String NUMBERS = "numbers";

    /** The name of a field that is absent from the document. */
    private static final String ABSENT = "absent";

    /** The name of the null field. */
    private static final String NOTHING = "nothing";

    /** The name of the nested object field. */
    private static final String NESTED = "nested";

    /** The name of the text field. */
    private static final String TEXT = "text";

    /** A default text value. */
    private static final String FALLBACK = "fallback";

    /**
     * Tests that text written from a parsed tree matches the original document.
     */
    @Test
    public void testToStringRoundTrip() {
        assertEquals(DOCUMENT, JsonTrees.parse(DOCUMENT).toString());
    }

    /**
     * Tests that a tree written with the typed avaje writer methods matches the original document.
     *
     * @throws Exception If the written JSON cannot be read back
     */
    @Test
    public void testWriterRoundTrip() throws Exception {
        final StringWriter output = new StringWriter();

        try (JsonWriter writer = IIIFJsonb.standard().writer(output)) {
            JsonTrees.write(writer, JsonTrees.parse(DOCUMENT));
        }

        assertEquals(JSON.readTree(DOCUMENT), JSON.readTree(output.toString()));
    }

    /**
     * Tests that integral numbers are kept exact and other numbers are stored as doubles.
     */
    @Test
    public void testNumbers() {
        final JsonTree numbers = JsonTrees.parse("[1e3,1.50,1.5e-3,42]");

        assertEquals("[1000,1.5,0.0015,42]", numbers.toString());
        assertEquals(42, numbers.get(3).asInt());
        assertEquals(1.5D, numbers.get(1).asDouble(), 0D);
        assertEquals("1000", numbers.get(0).asText());
    }

    /**
     * Tests the accessors for missing and null values.
     */
    @Test
    public void testMissingAndNullValues() {
        final JsonTree tree = JsonTrees.parse(DOCUMENT);

        assertNull(tree.get(ABSENT));
        assertFalse(tree.has(ABSENT));
        assertTrue(tree.path(ABSENT).isMissingNode());
        assertEquals("", tree.path(ABSENT).asText());
        assertEquals(FALLBACK, tree.path(ABSENT).asText(FALLBACK));
        assertTrue(tree.get(NOTHING).isNull());
        assertEquals("null", tree.get(NOTHING).asText());
        assertNull(tree.get(NOTHING).asText(null));
        assertEquals(0, tree.path(ABSENT).asInt());
        assertTrue(tree.path(NUMBERS).path(99).isMissingNode());
    }

    /**
     * Tests the accessors for containers and scalars.
     */
    @Test
    public void testContainersAndScalars() {
        final JsonTree tree = JsonTrees.parse(DOCUMENT);

        assertTrue(tree.isObject());
        assertEquals(5, tree.size());
        assertTrue(tree.get(NUMBERS).isArray());
        assertEquals(5, tree.get(NUMBERS).size());
        assertTrue(tree.get(TEXT).isTextual());
        assertTrue(tree.get(TEXT).isValueNode());
        assertTrue(tree.get("flags").get(0).asBoolean());
        assertTrue(tree.get(NESTED).get("empty").isEmpty());
        assertEquals("", tree.get(NESTED).asText());
        assertEquals("{\"id\":\"x\"}", JsonTree.object().put("id", "x").toString());
    }
}
