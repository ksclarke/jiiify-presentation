package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the avaje {@code partOf} adapter.
 */
public class PartOfAdapterTest {

    /** A test manifest ID. */
    private static final String MANIFEST_ID = "https://example.org/manifest";

    /** The manifest resource type. */
    private static final String MANIFEST = "Manifest";

    /** A test manifest ID as a JSON string. */
    private static final String MANIFEST_ID_JSON = "\"https://example.org/manifest\"";

    /**
     * Checks that reference objects keep their ID and type.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testReferencedObject() throws Exception {
        final String json = "{\"id\":\"https://example.org/manifest\",\"type\":\"Manifest\"}";
        final PartOf partOf = IIIFJsonb.standard().type(PartOf.class).fromJson(json);

        assertEquals(MANIFEST_ID, partOf.getID());
        assertEquals(MANIFEST, partOf.getType().orElseThrow());
        assertEquals(JSON.readTree(json), JSON.readTree(IIIFJsonb.standard().type(PartOf.class).toJson(partOf)));
    }

    /**
     * Checks that URI-link mode writes reference objects as strings.
     */
    @Test
    public void testReferenceURILink() {
        final PartOf partOf = new PartOf(MANIFEST_ID, MANIFEST, false);

        assertEquals(MANIFEST_ID_JSON, IIIFJsonb.uriLinks().type(PartOf.class).toJson(partOf));
    }

    /**
     * Checks that type-less URI references remain URI strings in standard mode.
     */
    @Test
    public void testTypeLessReferenceRemainsURI() {
        final PartOf partOf = IIIFJsonb.standard().type(PartOf.class).fromJson(MANIFEST_ID_JSON);

        assertEquals(MANIFEST_ID_JSON, IIIFJsonb.standard().type(PartOf.class).toJson(partOf));
    }

    /**
     * Checks that embedded resources omit their context.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testEmbeddedResourceOmitsContext() throws Exception {
        final String json = "{\"@context\":\"https://iiif.io/api/presentation/3/context.json\","
                + "\"id\":\"https://example.org/collection\",\"type\":\"Collection\"}";
        final PartOf partOf = IIIFJsonb.standard().type(PartOf.class).fromJson(json);
        final JsonNode found = JSON.readTree(IIIFJsonb.standard().type(PartOf.class).toJson(partOf));

        assertFalse(found.has("@context"));
        assertEquals("Collection", found.get("type").asText());
    }

    /**
     * Checks that a malformed reference without a type is rejected.
     */
    @Test
    public void testMissingType() {
        final String json = "{\"id\":\"https://example.org/manifest\",\"label\":{}}";

        assertThrows(IllegalArgumentException.class,
                () -> IIIFJsonb.standard().type(PartOf.class).fromJson(json));
    }
}
