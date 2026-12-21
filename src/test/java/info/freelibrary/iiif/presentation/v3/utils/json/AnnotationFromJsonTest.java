
package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.ContentStateAnnotation;

/**
 * Tests reading annotations with avaje.
 */
public class AnnotationFromJsonTest {

    /**
     * Tests reading an annotation with a known motivation.
     */
    @Test
    public void testDeserializeKnownMotivation() throws Exception {
        final String json = """
            {
              "id": "http://example.org/anno1",
              "motivation": "contentState",
              "target": "http://example.org/canvas"
            }
            """;

        final Annotation<?> result = IIIFJsonb.standard().type(Annotation.class).fromJson(json);

        assertNotNull(result);
        assertTrue(result instanceof ContentStateAnnotation);
        assertEquals("http://example.org/anno1", result.getID());
    }
}
