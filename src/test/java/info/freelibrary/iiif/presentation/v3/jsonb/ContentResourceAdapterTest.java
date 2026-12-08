package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;


import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Tests the native content resource adapters, reached through the annotation bodies they appear in.
 */
public class ContentResourceAdapterTest {

    /** The start of the test annotations' JSON. */
    private static final String ANNOTATION_HEAD = "{\"id\":\"https://example.org/anno/";

    /** The annotation fields shared by the test annotations. */
    private static final String ANNOTATION_TAIL = "\"type\":\"Annotation\",\"motivation\":\"painting\",";

    /** The target shared by the test annotations. */
    private static final String TARGET_TAIL = "\"target\":\"https://example.org/canvas\"}";

    /** The body field name. */
    private static final String BODY = "body";

    /** The image identifier used by the test annotations. */
    private static final String IMAGE_ID = "https://example.org/image.jpg";

    /** The language field name. */
    private static final String LANGUAGE = "language";

    /**
     * Checks that an image with a service round trips and that the service survives.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testImageWithServiceRoundTrip() throws Exception {
        final String json = ANNOTATION_HEAD + "1\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"" + IMAGE_ID + "\",\"type\":\"Image\",\"format\":\"image/jpeg\","
                + "\"width\":640,\"height\":480,\"service\":[{\"@id\":\"https://example.org/iiif/image\","
                + "\"@type\":\"ImageService3\",\"profile\":\"level2\"}]},"
                + TARGET_TAIL;

        // A version 3 image service is written with the version 3 ID and type keys
        assertEquals(expected(json.replace("\"@id\"", "\"id\"").replace("\"@type\"", "\"type\"")), readBack(json));
        assertTrue(readBack(json).get(BODY).has("service"));
    }

    /**
     * Checks that a video keeps its dimensions and duration.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testVideoDimensionsAndDuration() throws Exception {
        final String json = ANNOTATION_HEAD + "2\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/video.mp4\",\"type\":\"Video\",\"format\":\"video/mp4\","
                + "\"width\":1920,\"height\":1080,\"duration\":12.5},"
                + TARGET_TAIL;
        final JsonTree body = readBack(json).get(BODY);

        assertEquals(1920, body.get("width").asInt());
        assertEquals(1080, body.get("height").asInt());
        assertEquals(12.5, body.get("duration").asDouble(), 0.0);
        assertEquals(expected(json), readBack(json));
    }

    /**
     * Checks that a single language is written as a string and several as an array.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testLanguageShapes() throws Exception {
        final String single = ANNOTATION_HEAD + "3\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/image/1\",\"type\":\"Image\",\"language\":\"en\"},"
                + TARGET_TAIL;
        final String several = ANNOTATION_HEAD + "4\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/image/2\",\"type\":\"Image\","
                + "\"language\":[\"en\",\"fr\"]}," + TARGET_TAIL;

        assertTrue(readBack(single).get(BODY).get(LANGUAGE).isTextual());
        assertTrue(readBack(several).get(BODY).get(LANGUAGE).isArray());
        assertEquals(2, readBack(several).get(BODY).get(LANGUAGE).size());
    }

    /**
     * Checks that a text resource with only an identifier is written as a bare string.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testBareTextContentIsWrittenAsString() throws Exception {
        final String json = ANNOTATION_HEAD + "5\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/text/1\",\"type\":\"Text\"},"
                + TARGET_TAIL;

        assertTrue(readBack(json).get(BODY).isTextual());
        assertEquals(expected(json.replace("{\"id\":\"https://example.org/text/1\",\"type\":\"Text\"}",
                "\"https://example.org/text/1\"")), readBack(json));
    }

    /**
     * Checks that a body with an unknown type is kept as its original JSON rather than rejected.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testUnknownBodyTypeIsKept() throws Exception {
        final String json = ANNOTATION_HEAD + "6\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/x\",\"type\":\"Nonsense\",\"custom\":\"kept\"},"
                + TARGET_TAIL;
        final JsonTree body = readBack(json).get(BODY);

        assertEquals("kept", body.get("custom").asText());
        assertEquals("Nonsense", body.get("type").asText());
    }

    /**
     * Checks that a canvas used as an annotation body, with a label, round trips.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testCanvasBodyWithLabelRoundTrip() throws Exception {
        final String json = ANNOTATION_HEAD + "7\"," + ANNOTATION_TAIL
                + "\"body\":{\"id\":\"https://example.org/canvas/2\",\"type\":\"Canvas\","
                + "\"label\":{\"en\":[\"Second canvas\"]}},"
                + TARGET_TAIL;

        assertEquals(expected(json), readBack(json));
        assertTrue(readBack(json).get(BODY).has("label"));
    }

    /**
     * Parses the JSON an annotation is expected to be written as.
     *
     * @param aJson The expected annotation JSON
     * @return The JSON as a tree
     */
    private static JsonTree expected(final String aJson) {
        return TestJson.readTree(aJson);
    }

    /**
     * Reads an annotation with avaje and writes it back, as a tree.
     *
     * @param aJson The annotation JSON
     * @return The avaje round trip of the annotation as a tree
     * @throws Exception If the annotation cannot be read or written
     */
    private static JsonTree readBack(final String aJson) throws Exception {
        return TestJson.readTree(IIIFJsonb.standard().type(Annotation.class).toJson(
                IIIFJsonb.standard().type(Annotation.class).fromJson(aJson)));
    }
}
