package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Rendering;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the generated avaje adapters for homepage, see also and rendering link properties.
 */
public class LinkPropertyAdapterTest {

    /** A homepage with a label, a format and a single-string language. */
    private static final String HOMEPAGE = "{\"id\":\"https://example.org/home\",\"type\":\"Text\","
            + "\"label\":{\"en\":[\"Home\"]},\"format\":\"text/html\",\"language\":[\"en\"]}";

    /**
     * Checks that a homepage is read and written back with its label, format and languages.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testHomepageRoundTrip() throws Exception {
        final Homepage homepage = IIIFJsonb.standard().type(Homepage.class).fromJson(HOMEPAGE);

        assertEquals("https://example.org/home", homepage.getID());
        final String output = IIIFJsonb.standard().type(Homepage.class).toJson(homepage);

        assertEquals(JSON.readTree(HOMEPAGE), JSON.readTree(output));
    }

    /**
     * Checks that a single-string language is accepted in place of an array.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testSingleStringLanguage() throws Exception {
        final String json = "{\"id\":\"https://example.org/see\",\"type\":\"Dataset\",\"language\":\"en\"}";
        final SeeAlso seeAlso = IIIFJsonb.standard().type(SeeAlso.class).fromJson(json);

        assertEquals(1, seeAlso.getLanguages().size());
        assertEquals("en", seeAlso.getLanguages().get(0));
    }

    /**
     * Checks that a rendering keeps its profile.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testRenderingProfile() throws Exception {
        final String json = "{\"id\":\"https://example.org/render.pdf\",\"type\":\"Text\","
                + "\"label\":{\"en\":[\"PDF\"]},\"format\":\"application/pdf\","
                + "\"profile\":\"https://example.org/profile\"}";
        final Rendering rendering = IIIFJsonb.standard().type(Rendering.class).fromJson(json);

        assertEquals(JSON.readTree(json), JSON.readTree(IIIFJsonb.standard().type(Rendering.class).toJson(rendering)));
    }

    /**
     * Checks that a homepage without a label is rejected, because the public constructor requires one.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test(expected = IllegalArgumentException.class)
    public void testHomepageWithoutLabelRejected() throws Exception {
        IIIFJsonb.standard().type(Homepage.class).fromJson("{\"id\":\"https://example.org/home\",\"type\":\"Text\"}");
    }

    /**
     * Checks that empty language lists are omitted from the output, as Jackson omits them.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testEmptyLanguagesOmitted() throws Exception {
        final String json = "{\"id\":\"https://example.org/see\",\"type\":\"Dataset\"}";
        final SeeAlso seeAlso = IIIFJsonb.standard().type(SeeAlso.class).fromJson(json);
        final String output = IIIFJsonb.standard().type(SeeAlso.class).toJson(seeAlso);

        assertFalse(JSON.readTree(output).has("language"));
    }
}
