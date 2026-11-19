package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the native provider adapter against Jackson and against its own rejection rules.
 */
public class ProviderAdapterTest {

    /** The provider ID used by the test providers. */
    private static final String ID = "https://example.org/provider";

    /** The logo ID used by the test providers. */
    private static final String LOGO_ID = "https://example.org/logo";

    /** The homepage ID used by the test providers. */
    private static final String HOMEPAGE_ID = "https://example.org/home";

    /** The JSON field that holds the logo list. */
    private static final String LOGO = "logo";

    /** The JSON field that holds the homepage list. */
    private static final String HOMEPAGE = "homepage";

    /** The JSON array opening bracket. */
    private static final String ARRAY_OPEN = "[";

    /** The JSON array closing bracket. */
    private static final String ARRAY_CLOSE = "]";

    /** The JSON object opening, up to and including the ID key. */
    private static final String OBJECT_START = "{\"id\":\"";

    /** The JSON for a logo image. */
    private static final String LOGO_JSON = OBJECT_START + LOGO_ID + "\",\"type\":\"Image\"}";

    /** The JSON for a homepage. */
    private static final String HOMEPAGE_JSON = OBJECT_START + HOMEPAGE_ID
            + "\",\"type\":\"Text\",\"label\":{\"en\":[\"Home\"]},\"format\":\"text/html\"}";

    /**
     * Checks that a provider with a homepage and a logo matches Jackson's output.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testFullProviderRoundTrip() throws Exception {
        final String json = provider(field(HOMEPAGE, array(HOMEPAGE_JSON)), field(LOGO, array(LOGO_JSON)));

        assertEquals(jacksonTree(json), JSON.readTree(roundTrip(json)));
    }

    /**
     * Checks that a single logo object is accepted in place of an array.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testSingleLogoObject() throws Exception {
        final String json = provider(field(LOGO, LOGO_JSON));

        assertEquals(jacksonTree(json), JSON.readTree(roundTrip(json)));
    }

    /**
     * Checks that a provider without homepages or logos omits those fields.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testOmitsEmptyLists() throws Exception {
        final String json = provider();
        final String output = roundTrip(json);

        assertEquals(jacksonTree(json), JSON.readTree(output));
        assertFalse(output.contains(HOMEPAGE));
        assertFalse(output.contains(LOGO));
    }

    /**
     * Checks that a provider whose type is not Agent is rejected.
     */
    @Test
    public void testWrongTypeRejected() {
        final String json = provider().replace("Agent", "Person");

        assertThrows(IllegalArgumentException.class, () -> roundTrip(json));
    }

    /**
     * Checks that a provider without a label is rejected.
     */
    @Test
    public void testMissingLabelRejected() {
        final String json = OBJECT_START + ID + "\",\"type\":\"Agent\"}";

        assertThrows(IllegalArgumentException.class, () -> roundTrip(json));
    }

    /**
     * Wraps a JSON value in an array.
     *
     * @param aValue The JSON value
     * @return The value inside a JSON array
     */
    private static String array(final String aValue) {
        return ARRAY_OPEN + aValue + ARRAY_CLOSE;
    }

    /**
     * Builds one JSON field from a name and a value that is already valid JSON.
     *
     * @param aName The field name
     * @param aValue The JSON value
     * @return The field in {@code "name":value} form
     */
    private static String field(final String aName, final String aValue) {
        return "\"" + aName + "\":" + aValue;
    }

    /**
     * Builds a provider JSON object with the given extra fields.
     *
     * @param aFields Extra JSON fields, each already in {@code "name":value} form
     * @return The provider JSON
     */
    private static String provider(final String... aFields) {
        final StringBuilder json = new StringBuilder(OBJECT_START + ID + "\",\"type\":\"Agent\","
                + "\"label\":{\"en\":[\"Example\"]}");

        for (final String field : aFields) {
            json.append(',').append(field);
        }

        return json.append('}').toString();
    }

    /**
     * Reads a provider through Jackson and writes it back as a tree.
     *
     * @param aJson The provider JSON
     * @return Jackson's output as a tree
     * @throws Exception If the JSON cannot be read
     */
    private static JsonNode jacksonTree(final String aJson) throws Exception {
        return JSON.readTree(JSON.writeValueAsString(JSON.readValue(aJson, Provider.class)));
    }

    /**
     * Reads and writes a provider through the avaje configuration.
     *
     * @param aJson The provider JSON
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Provider.class).toJson(jsonb.type(Provider.class).fromJson(aJson));
    }
}
