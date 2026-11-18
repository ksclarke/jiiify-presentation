package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the avaje annotation target adapter.
 */
public class TargetAdapterTest {

    /** The JSON type key. */
    private static final String TYPE = "type";

    /** The JSON partOf key. */
    private static final String PART_OF = "partOf";

    /**
     * Checks URI-form targets.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testStringTarget() throws Exception {
        final String json = "\"https://example.org/canvas\"";
        final Target target = IIIFJsonb.standard().type(Target.class).fromJson(json);

        assertEquals("https://example.org/canvas", target.getID());
        assertEquals(JSON.readTree(json), JSON.readTree(IIIFJsonb.standard().type(Target.class).toJson(target)));
    }

    /**
     * Checks SpecificResource targets with selectors and style classes.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testSpecificResourceWithSelectorAndStyleClass() throws Exception {
        final String json = "{\"type\":\"SpecificResource\","
                + "\"source\":\"https://example.org/canvas#xywh=1,2,3,4\","
                + "\"selector\":{\"type\":\"FragmentSelector\","
                + "\"conformsTo\":\"http://www.w3.org/TR/media-frags/\","
                + "\"value\":\"xywh=1,2,3,4\"},\"styleClass\":\"highlight\"}";
        final Target target = IIIFJsonb.standard().type(Target.class).fromJson(json);
        final String output = IIIFJsonb.standard().type(Target.class).toJson(target);
        final JsonNode found = JSON.readTree(output);

        assertEquals("SpecificResource", found.get(TYPE).asText());
        assertEquals("highlight", found.get("styleClass").asText());
        assertTrue(found.has("selector"));
    }

    /**
     * Checks that a single partOf value is accepted and written as an array.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testCanvasWithSinglePartOf() throws Exception {
        final String json = "{\"id\":\"https://example.org/canvas\",\"type\":\"Canvas\","
                + "\"partOf\":{\"id\":\"https://example.org/manifest\",\"type\":\"Manifest\"}}";
        final Target target = IIIFJsonb.standard().type(Target.class).fromJson(json);
        final JsonNode found = JSON.readTree(IIIFJsonb.standard().type(Target.class).toJson(target));

        assertTrue(found.get(PART_OF).isArray());
        assertEquals("Manifest", found.get(PART_OF).get(0).get(TYPE).asText());
    }
}
