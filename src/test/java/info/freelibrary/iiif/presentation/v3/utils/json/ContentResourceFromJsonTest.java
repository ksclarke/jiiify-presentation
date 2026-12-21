
package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;

/**
 * Tests reading content resources whose class isn't known in advance with avaje.
 */
public class ContentResourceFromJsonTest {

    /**
     * Tests deserialization of a valid ImageContent resource.
     */
    @Test
    public void testDeserializeImageContent() throws IOException {
        final String json = """
            {
              \"id\": \"https://example.org/image.jpg\",
              \"type\": \"Image\"
            }
            """;

        final ContentResource<?> resource = IIIFJsonb.standard().type(ContentResource.class).fromJson(json);

        assertTrue(resource instanceof ImageContent);
        assertEquals("https://example.org/image.jpg", resource.getID());
    }

    /**
     * Tests deserialization with an unsupported type.
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializeUnsupportedType() throws IOException {
        final String json = """
            {
              \"id\": \"https://example.org/unknown\",
              \"type\": \"UnknownType\"
            }
            """;

        IIIFJsonb.standard().type(ContentResource.class).fromJson(json);
    }
}
