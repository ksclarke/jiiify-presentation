package info.freelibrary.iiif.presentation.v3.utils.json;

import static info.freelibrary.iiif.presentation.v3.ContextList.PRESENTATION_CONTEXT_URI;
import static org.junit.Assert.assertEquals;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.StringUtils;
import org.junit.Test;

import java.net.URI;
import java.util.List;

/**
 * Tests reading and writing a resource's list of contexts with avaje. A context list is only ever written as part of
 * a resource, so these tests use a manifest.
 */
public class ContextListFromJsonTest {

    /** The rest of a minimal manifest, after its context. */
    private static final String MANIFEST_TAIL =
            ",\"id\":\"https://example.org/manifest\",\"type\":\"Manifest\",\"label\":{\"none\":[\"A manifest\"]}}";

    /**
     * Tests reading the required context from a single string.
     */
    @Test
    public void testDeserializeDefaultContext() {
        final String json = StringUtils.format("{\"{}\":\"{}\"", JsonKeys.CONTEXT, PRESENTATION_CONTEXT_URI);
        final Manifest manifest = IIIFJsonb.standard().type(Manifest.class).fromJson(json + MANIFEST_TAIL);

        assertEquals(List.of(PRESENTATION_CONTEXT_URI), manifest.getContexts());
    }

    /**
     * Tests that extension contexts are read in order, with the presentation context moved to the end and written only
     * once.
     */
    @Test
    public void testDeserializeAndSerializeContextOrder() {
        final URI firstExtension = URI.create("https://example.org/context/first");
        final URI secondExtension = URI.create("https://example.org/context/second");
        final String json = StringUtils.format("{\"{}\":[\"{}\",\"{}\",\"{}\",\"{}\"]", JsonKeys.CONTEXT,
                firstExtension, PRESENTATION_CONTEXT_URI, secondExtension, PRESENTATION_CONTEXT_URI);
        final Manifest manifest = IIIFJsonb.standard().type(Manifest.class).fromJson(json + MANIFEST_TAIL);

        assertEquals(List.of(firstExtension, secondExtension, PRESENTATION_CONTEXT_URI), manifest.getContexts());
        assertEquals(
                StringUtils.format("[\"{}\",\"{}\",\"{}\"]", firstExtension, secondExtension, PRESENTATION_CONTEXT_URI),
                TestJson.readTree(IIIFJsonb.standard().toJson(manifest)).get(JsonKeys.CONTEXT).toString());
    }
}
