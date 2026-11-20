package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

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

    /** The JSON key of a resource's context. */
    private static final String CONTEXT_KEY = "@context";

    /** The JSON key of a resource's type. */
    private static final String TYPE_KEY = "type";

    /** The IIIF presentation context URI, as a JSON property prefix. */
    private static final String CONTEXT_PREFIX = "{\"@context\":\"https://iiif.io/api/presentation/3/context.json\",";

    /** An annotation page ID used by the annotation collection test. */
    private static final String PAGE_ID = "https://example.org/page1";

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
        final String json = CONTEXT_PREFIX
                + "\"id\":\"https://example.org/collection\",\"type\":\"Collection\","
                + "\"label\":{\"en\":[\"Collection\"]}}";
        final PartOf partOf = IIIFJsonb.standard().type(PartOf.class).fromJson(json);
        final JsonNode found = JSON.readTree(IIIFJsonb.standard().type(PartOf.class).toJson(partOf));

        assertFalse(found.has(CONTEXT_KEY));
        assertEquals("Collection", found.get(TYPE_KEY).asText());
    }

    /**
     * Checks that an embedded manifest is written without its context, matching Jackson.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testEmbeddedManifestOmitsContext() throws Exception {
        final String json = CONTEXT_PREFIX + "\"id\":\"https://example.org/manifest\",\"type\":\"Manifest\","
                + "\"label\":{\"en\":[\"Manifest\"]}}";
        final PartOf partOf = IIIFJsonb.standard().type(PartOf.class).fromJson(json);
        final JsonNode found = JSON.readTree(IIIFJsonb.standard().type(PartOf.class).toJson(partOf));
        final JsonNode expected = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, PartOf.class)));

        assertFalse(found.has(CONTEXT_KEY));
        assertEquals(expected, found);
    }

    /**
     * Checks that an embedded annotation collection round-trips with Jackson parity, and that URI-link mode writes its
     * first page as a string.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testEmbeddedAnnotationCollection() throws Exception {
        final String json = "{\"id\":\"https://example.org/annotations\",\"type\":\"AnnotationCollection\","
                + "\"label\":{\"en\":[\"Annotations\"]},"
                + "\"first\":{\"id\":\"" + PAGE_ID + "\",\"type\":\"AnnotationPage\"}}";
        final PartOf partOf = IIIFJsonb.standard().type(PartOf.class).fromJson(json);
        final JsonNode found = JSON.readTree(IIIFJsonb.standard().type(PartOf.class).toJson(partOf));

        assertEquals("AnnotationCollection", found.get(TYPE_KEY).asText());
        assertEquals(PAGE_ID, found.get("first").get("id").asText());
        assertTrue(IIIFJsonb.uriLinks().type(PartOf.class).toJson(partOf).contains(PAGE_ID));
    }

    /**
     * Checks that an unsupported embedded type is rejected.
     */
    @Test
    public void testUnsupportedEmbeddedType() {
        final String json = "{\"id\":\"https://example.org/image\",\"type\":\"Image\",\"width\":100}";

        assertThrows(IllegalArgumentException.class,
                () -> IIIFJsonb.standard().type(PartOf.class).fromJson(json));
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
