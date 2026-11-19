package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import io.avaje.jsonb.Jsonb;

/**
 * Tests the avaje annotation page adapter against the Jackson output.
 */
public class AnnotationPageAdapterTest {

    /** The ID of the first page. */
    private static final String PAGE_ONE = "https://example.org/page/1";

    /** The ID of the second page. */
    private static final String PAGE_TWO = "https://example.org/page/2";

    /** The ID of the third page. */
    private static final String PAGE_THREE = "https://example.org/page/3";

    /** The name of the next page field. */
    private static final String NEXT = "next";

    /** The name of the previous page field. */
    private static final String PREV = "prev";

    /** The opening of a JSON object with an ID field. */
    private static final String ID_OPEN = "{\"id\":\"";

    /** The type field of an annotation page, followed by a comma. */
    private static final String PAGE_TYPE = "\",\"type\":\"AnnotationPage\",";

    /** A painting page with a single painting annotation. */
    private static final String PAINTING_PAGE_JSON = ID_OPEN + PAGE_ONE + PAGE_TYPE
            + "\"label\":{\"en\":[\"Page one\"]},\"items\":[{\"id\":\"https://example.org/anno/1\","
            + "\"type\":\"Annotation\",\"motivation\":\"painting\",\"body\":{\"id\":\"https://example.org/image.jpg\","
            + "\"type\":\"Image\",\"format\":\"image/jpeg\",\"width\":100,\"height\":80},"
            + "\"target\":\"https://example.org/canvas/1\"}]}";

    /** An external page with the presentation context and no items. */
    private static final String EXTERNAL_PAGE_JSON = "{\"@context\":\"http://iiif.io/api/presentation/3/context.json\","
            + "\"id\":\"https://example.org/external\",\"type\":\"AnnotationPage\"}";

    /** A page with next and previous pages, which are embedded as objects. */
    private static final String NAVIGATION_PAGE_JSON = ID_OPEN + PAGE_TWO + PAGE_TYPE
            + "\"next\":{\"id\":\"" + PAGE_THREE + "\",\"type\":\"AnnotationPage\"},"
            + "\"prev\":\"" + PAGE_ONE + "\"}";

    /** A page that is not an annotation page. */
    private static final String WRONG_TYPE_JSON = "{\"id\":\"https://example.org/page/9\",\"type\":\"Canvas\"}";

    /** A page with no items, which should not write an items field. */
    private static final String EMPTY_PAGE_JSON = "{\"id\":\"https://example.org/page/empty\","
            + "\"type\":\"AnnotationPage\",\"items\":[]}";

    /**
     * Checks that a painting page round-trips to the same output as Jackson.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testPaintingPageParity() throws Exception {
        assertParity(PAINTING_PAGE_JSON);
    }

    /**
     * Checks that an external page keeps its presentation context.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testExternalContextIsKept() throws Exception {
        final String output = roundTrip(EXTERNAL_PAGE_JSON, IIIFJsonb.standard());

        assertTrue(output, output.contains("\"@context\""));
        assertParity(EXTERNAL_PAGE_JSON);
    }

    /**
     * Checks that next and previous pages are written as nested pages by default.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testNavigationWrittenAsNestedPages() throws Exception {
        final JsonNode output = JSON.readTree(roundTrip(NAVIGATION_PAGE_JSON, IIIFJsonb.standard()));

        assertTrue(output.get(NEXT).isObject());
        assertTrue(output.get(PREV).isObject());
        assertEquals(PAGE_ONE, output.get(PREV).get("id").asText());
    }

    /**
     * Checks that next and previous pages are written as ID strings when URI links are requested.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testNavigationWrittenAsUris() throws Exception {
        final JsonNode output = JSON.readTree(roundTrip(NAVIGATION_PAGE_JSON, IIIFJsonb.uriLinks()));

        assertTrue(output.get(NEXT).isTextual());
        assertEquals(PAGE_THREE, output.get(NEXT).asText());
        assertEquals(PAGE_ONE, output.get(PREV).asText());
    }

    /**
     * Checks that a page with a type other than AnnotationPage is rejected.
     */
    @Test
    public void testWrongTypeIsRejected() {
        try {
            roundTrip(WRONG_TYPE_JSON, IIIFJsonb.standard());
            fail("A page with a type other than AnnotationPage should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage(), details.getMessage().contains("Expected an annotation page"));
        }
    }

    /**
     * Checks that a page with an empty item list does not write an items field.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testEmptyItemsAreOmitted() throws Exception {
        final String output = roundTrip(EMPTY_PAGE_JSON, IIIFJsonb.standard());

        assertFalse(output, output.contains("\"items\""));
        assertParity(EMPTY_PAGE_JSON);
    }

    /**
     * Asserts that the avaje round trip of a page matches the Jackson round trip as JSON trees.
     *
     * @param aJson The annotation page JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertParity(final String aJson) throws Exception {
        final JsonNode avaje = JSON.readTree(roundTrip(aJson, IIIFJsonb.standard()));
        final JsonNode jackson = JSON.readTree(JSON.writeValueAsString(JSON.readValue(aJson, AnnotationPage.class)));

        assertEquals(jackson, avaje);
    }

    /**
     * Reads and writes an annotation page through the given avaje configuration.
     *
     * @param aJson The annotation page JSON
     * @param aJsonb The avaje configuration
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson, final Jsonb aJsonb) {
        return aJsonb.type(AnnotationPage.class).toJson(aJsonb.type(AnnotationPage.class).fromJson(aJson));
    }
}
