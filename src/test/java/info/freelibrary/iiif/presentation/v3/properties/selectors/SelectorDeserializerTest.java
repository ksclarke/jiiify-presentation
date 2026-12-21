
package info.freelibrary.iiif.presentation.v3.properties.selectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.AbstractTest;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.json.Json;

/**
 * Tests of selector deserialization.
 */
public class SelectorDeserializerTest extends AbstractTest {

    /**
     * Tests deserializing AudioContentSelector.
     */
    @Test
    public void testAudioContentSelector() {
        final String json = IIIFJsonb.standard().toJson(new AudioContentSelector());
        final Selector selector = IIIFJsonb.standard().type(Selector.class).fromJson(json);

        assertEquals(AudioContentSelector.class.getSimpleName(), selector.getType());
    }

    /**
     * Tests deserializing ImageApiSelector.
     */
    @Test
    public void testImageApiSelector() throws IOException {
        final String json = IIIFJsonb.standard().toJson(new ImageApiSelector());
        final Selector selector = IIIFJsonb.standard().type(Selector.class).fromJson(json);

        assertTrue(((ImageApiSelector) selector).getRegion().isEmpty());
    }

    /**
     * Tests deserializing JSON without a required <code>type</code> property.
     */
    @Test
    public void testImageApiSelectorMissingType() {
        final String json = Json.object().add(ImageApiSelector.REGION, ImageApiSelector.DEFAULT_REGION).toString();

        assertNull(IIIFJsonb.standard().type(Selector.class).fromJson(json));
    }

    /**
     * Tests deserializing a partial ImageApiSelector (which is valid).
     */
    @Test
    public void testImageApiSelectorPartialJSON() {
        final String json = Json.object().add(ImageApiSelector.REGION, ImageApiSelector.DEFAULT_REGION)
                .add(JsonKeys.TYPE, ImageApiSelector.class.getSimpleName()).toString();
        final Selector selector = IIIFJsonb.standard().type(Selector.class).fromJson(json);

        assertEquals(ImageApiSelector.DEFAULT_REGION, ((ImageApiSelector) selector).getRegion().get());
    }

    /**
     * Tests deserializing MediaFragmentSelector.
     */
    @Test
    public void testMediaFragmentSelector() {
        final String rawMediaFragment = "xywh=0,0,50,50";
        final String json = IIIFJsonb.standard().toJson(new MediaFragmentSelector(rawMediaFragment));
        final MediaFragmentSelector selector =
                (MediaFragmentSelector) IIIFJsonb.standard().type(Selector.class).fromJson(json);

        assertEquals("FragmentSelector", selector.getType()); // Don't use class name here so we know if it changes
        assertEquals(rawMediaFragment, selector.toString());
    }

    /**
     * Tests deserializing VisualContentSelector.
     */
    @Test
    public void testVisualContentSelector() {
        final String json = IIIFJsonb.standard().toJson(new VisualContentSelector());
        final Selector selector = IIIFJsonb.standard().type(Selector.class).fromJson(json);

        assertEquals(VisualContentSelector.class.getSimpleName(), selector.getType());
    }
}
