package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.properties.selectors.ImageApiSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.PointSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the avaje selector adapter's round trips and rejection of invalid selectors.
 */
public class SelectorAdapterTest {

    /** A point selector with a time and both coordinates. */
    private static final String POINT = "{\"type\":\"PointSelector\",\"t\":12.5,\"x\":10,\"y\":20}";

    /** An image API selector with its optional fields. */
    private static final String IMAGE_API = "{\"type\":\"ImageApiSelector\",\"region\":\"full\",\"size\":\"max\","
            + "\"rotation\":\"0\",\"quality\":\"default\",\"format\":\"jpg\"}";

    /** A media fragment selector with the specification URI. */
    private static final String FRAGMENT = "{\"type\":\"FragmentSelector\","
            + "\"conformsTo\":\"http://www.w3.org/TR/media-frags/\",\"value\":\"xywh=0,0,100,100\"}";

    /**
     * Checks that a point selector round trips through the adapter with the same fields as Jackson.
     *
     * @throws Exception If the selector cannot be converted
     */
    @Test
    public void testPointSelector() throws Exception {
        assertRoundTrip(POINT);
    }

    /**
     * Checks that an image API selector round trips through the adapter.
     *
     * @throws Exception If the selector cannot be converted
     */
    @Test
    public void testImageApiSelector() throws Exception {
        final Selector selector = IIIFJsonb.standard().type(Selector.class).fromJson(IMAGE_API);

        assertTrue(selector instanceof ImageApiSelector);
        assertRoundTrip(IMAGE_API);
    }

    /**
     * Checks that a media fragment selector round trips through the adapter.
     *
     * @throws Exception If the selector cannot be converted
     */
    @Test
    public void testFragmentSelector() throws Exception {
        assertRoundTrip(FRAGMENT);
    }

    /**
     * Checks that a fragment selector with an unknown conformsTo is rejected.
     *
     * @throws Exception If the selector cannot be converted
     */
    @Test
    public void testUnknownFragmentSpecificationIsRejected() throws Exception {
        final String json = "{\"type\":\"FragmentSelector\",\"conformsTo\":\"http://example.org/other\","
                + "\"value\":\"xywh=0,0,1,1\"}";

        try {
            IIIFJsonb.standard().type(Selector.class).fromJson(json);
            fail("A fragment selector with an unknown conformsTo should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains("conformsTo"));
        }
    }

    /**
     * Checks that a point selector with neither a time nor both coordinates is rejected.
     *
     * @throws Exception If the selector cannot be converted
     */
    @Test
    public void testIncompletePointIsRejected() throws Exception {
        try {
            IIIFJsonb.standard().type(Selector.class).fromJson("{\"type\":\"PointSelector\",\"x\":10}");
            fail("A point selector without a time or both coordinates should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains("point selector"));
        }
    }

    /**
     * Checks that a point selector writes its time and coordinates with the same type as its Jackson output.
     *
     * @throws Exception If the selector cannot be converted
     */
    @Test
    public void testPointOutputMatchesType() throws Exception {
        final PointSelector selector = (PointSelector) IIIFJsonb.standard().type(Selector.class).fromJson(POINT);
        final JsonNode output = JSON.readTree(IIIFJsonb.standard().type(Selector.class).toJson(selector));

        assertEquals("PointSelector", output.get("type").asText());
        assertEquals(10, output.get("x").asInt());
    }

    /**
     * Asserts that a selector JSON string round trips to the same tree as Jackson's output.
     *
     * @param aJson The selector JSON
     * @throws Exception If the selector cannot be converted
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        final Selector selector = IIIFJsonb.standard().type(Selector.class).fromJson(aJson);
        final JsonNode avajeOutput = JSON.readTree(IIIFJsonb.standard().type(Selector.class).toJson(selector));
        final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(aJson, Selector.class)));

        assertEquals(jacksonOutput, avajeOutput);
    }
}
