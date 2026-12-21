
package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.annotation.Target;

/**
 * Tests reading annotation targets with avaje.
 */
public class TargetFromJsonTest {

    /**
     * Tests deserialization of a CanvasTarget with a single partOf.
     */
    @Test
    public void testDeserializeCanvasTargetSinglePartOf() throws Exception {
        final String json = """
            {
                "id": "https://example.org/canvas",
                "type": "Canvas",
                "partOf": {
                    "id": "https://example.org/manifest",
                    "type": "Manifest"
                }
            }
            """;

        assertEquals("https://example.org/canvas", IIIFJsonb.standard().type(Target.class).fromJson(json).getID());
    }

    /**
     * Tests that an exception is thrown if required fields are missing for a SpecificResource.
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializeMissingSourceThrowsException() throws Exception {
        final String json = """
            {
                "id": "https://example.org/target",
                "type": "SpecificResource"
            }
            """;

        IIIFJsonb.standard().type(Target.class).fromJson(json);
    }

    /**
     * Tests deserialization of a SpecificResource target.
     */
    @Test
    public void testDeserializeSpecificResource() throws Exception {
        final String json = """
            {
                "id": "https://example.org/target",
                "type": "SpecificResource",
                "source": {
                    "id": "https://example.org/source"
                },
                "selector": {
                    "type": "FragmentSelector",
                    "value": "xywh=100,100,300,300"
                },
                "styleClass": "highlight"
            }
            """;

        final Target target = IIIFJsonb.standard().type(Target.class).fromJson(json);
        final SpecificResource specificResource;

        assertTrue(target instanceof SpecificResource);
        specificResource = (SpecificResource) target;
        assertEquals("https://example.org/target", specificResource.getID());
        assertTrue(specificResource.getSelector().isPresent());
        assertEquals("highlight", specificResource.getStyleClass().orElse(null));
    }

    /**
     * Tests deserialization of a simple string target.
     */
    @Test
    public void testDeserializeTextualTarget() throws Exception {
        final String json = "\"https://example.org/simple-target\"";
        final Target target = IIIFJsonb.standard().type(Target.class).fromJson(json);

        assertEquals("https://example.org/simple-target", target.getID());
    }
}
