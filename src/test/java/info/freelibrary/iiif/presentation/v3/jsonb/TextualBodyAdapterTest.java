package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.CommentingAnnotation;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the avaje textual body and other content handling inside annotations.
 */
public class TextualBodyAdapterTest {

    /** The annotation fields shared by the test annotations. */
    private static final String ANNOTATION_TAIL = "\"type\":\"Annotation\",\"motivation\":\"commenting\",";

    /** The start of the test annotations' JSON. */
    private static final String ANNOTATION_HEAD = "{\"id\":\"https://example.org/anno/";

    /** The target shared by the test annotations. */
    private static final String TARGET_TAIL = "\"target\":\"https://example.org/canvas\"}";

    /** The body field name. */
    private static final String BODY = "body";

    /** A commenting annotation with a textual body that has a language, format and purpose. */
    private static final String TEXTUAL_BODY = ANNOTATION_HEAD + "10\","
            + ANNOTATION_TAIL
            + "\"body\":{\"id\":\"https://example.org/body/10\",\"type\":\"TextualBody\",\"value\":\"A comment\","
            + "\"language\":\"en\",\"format\":\"text/plain\",\"purpose\":\"commenting\"},"
            + TARGET_TAIL;

    /**
     * Checks that a textual body with a language, format and purpose round trips with Jackson's output.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testTextualBodyRoundTrip() throws Exception {
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(TEXTUAL_BODY);

        assertTrue(annotation instanceof CommentingAnnotation);
        assertEquals(jacksonRoundTrip(TEXTUAL_BODY), readBack(annotation));
    }

    /**
     * Checks that a textual body without an ID is written without one.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testTextualBodyWithoutIDOmitsID() throws Exception {
        final String json = ANNOTATION_HEAD + "11\"," + ANNOTATION_TAIL
                + "\"body\":{\"type\":\"TextualBody\",\"value\":\"No ID\"}," + TARGET_TAIL;
        final JsonNode body = readBack(IIIFJsonb.standard().type(Annotation.class).fromJson(json)).get(BODY);

        assertFalse(body.has("id"));
        assertEquals("No ID", body.get("value").asText());
    }

    /**
     * Checks that a textual body with an unknown purpose is rejected.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testUnknownTextualBodyPurposeIsRejected() throws Exception {
        final String json = ANNOTATION_HEAD + "12\"," + ANNOTATION_TAIL
                + "\"body\":{\"type\":\"TextualBody\",\"value\":\"Bad\",\"purpose\":\"notAPurpose\"},"
                + TARGET_TAIL;

        try {
            IIIFJsonb.standard().type(Annotation.class).fromJson(json);
            fail("A textual body with an unknown purpose should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage().contains("notAPurpose"));
        }
    }

    /**
     * Checks that a body of unknown type is kept as its original JSON.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testOtherContentIsKept() throws Exception {
        final String json = ANNOTATION_HEAD + "13\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/other/1\",\"type\":\"Unknown\",\"custom\":\"kept\"},"
                + TARGET_TAIL;
        final JsonNode body = readBack(IIIFJsonb.standard().type(Annotation.class).fromJson(json)).get(BODY);

        assertEquals("kept", body.get("custom").asText());
        assertEquals("Unknown", body.get("type").asText());
    }

    /**
     * Checks that a body given as a plain URI string is kept as that string.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testStringBodyIsKept() throws Exception {
        final String uri = "https://example.org/body/14";
        final String json = ANNOTATION_HEAD + "14\"," + ANNOTATION_TAIL + "\"body\":\"" + uri + "\"," + TARGET_TAIL;
        final JsonNode body = readBack(IIIFJsonb.standard().type(Annotation.class).fromJson(json)).get(BODY);

        assertTrue(body.isTextual());
        assertEquals(uri, body.asText());
    }

    /**
     * Reads an annotation with Jackson and writes it back, so the avaje output can be compared with Jackson's.
     *
     * @param aJson The annotation JSON
     * @return Jackson's round trip of the annotation as a tree
     * @throws Exception If the annotation cannot be read or written
     */
    private static JsonNode jacksonRoundTrip(final String aJson) throws Exception {
        return JSON.readTree(JSON.writeValueAsString(JSON.readValue(aJson, Annotation.class)));
    }

    /**
     * Writes an annotation with the standard configuration and reads it back as a tree.
     *
     * @param aAnnotation The annotation to write
     * @return The written annotation as a tree
     * @throws Exception If the annotation cannot be written
     */
    private static JsonNode readBack(final Annotation<?> aAnnotation) throws Exception {
        return JSON.readTree(IIIFJsonb.standard().type(Annotation.class).toJson(aAnnotation));
    }
}
