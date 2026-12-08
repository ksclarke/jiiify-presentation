package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;


import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.CommentingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ContentStateAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;

import info.freelibrary.iiif.presentation.v3.utils.json.JsonParsingException;
import org.junit.Test;

/**
 * Tests the avaje annotation adapter.
 */
public class AnnotationAdapterTest {

    /** The target tail shared by several test annotations. */
    private static final String TARGET_TAIL = "\"target\":\"https://example.org/canvas\"}";

    /** A painting annotation that has a single image body. */
    private static final String PAINTING = "{\"id\":\"https://example.org/anno/1\",\"type\":\"Annotation\","
            + "\"motivation\":\"painting\",\"body\":{\"id\":\"https://example.org/image.jpg\",\"type\":\"Image\","
            + "\"format\":\"image/jpeg\"},\"target\":\"https://example.org/canvas\"}";

    /**
     * Checks that a painting annotation is read as a painting annotation and written back unchanged.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testPaintingAnnotation() throws Exception {
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(PAINTING);

        assertTrue(annotation instanceof PaintingAnnotation);
        assertEquals(TestJson.readTree(PAINTING), readBack(annotation));
    }

    /**
     * Checks that a supplementing annotation is read and written back with its time mode and label.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testSupplementingAnnotation() throws Exception {
        final String json = "{\"id\":\"https://example.org/anno/2\",\"type\":\"Annotation\","
                + "\"motivation\":\"supplementing\",\"timeMode\":\"trim\","
                + "\"label\":{\"en\":[\"Supplement\"]},\"body\":{\"type\":\"TextualBody\",\"value\":\"Hello\"},"
                + "\"target\":\"https://example.org/canvas#t=0,10\"}";
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(json);

        assertTrue(annotation instanceof SupplementingAnnotation);
        assertEquals(TestJson.readTree(json), readBack(annotation));
    }

    /**
     * Checks that a commenting annotation with an object body is read as a web annotation.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testCommentingAnnotation() throws Exception {
        final String body = "{\"id\":\"https://example.org/text.txt\",\"type\":\"Text\",\"format\":\"text/plain\"}";
        final String json = "{\"id\":\"https://example.org/anno/3\",\"type\":\"Annotation\","
                + "\"motivation\":\"commenting\",\"body\":" + body + "," + TARGET_TAIL;
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(json);

        assertTrue(annotation instanceof CommentingAnnotation);
        // A text body whose format is the one its ID's extension implies is written as its bare ID; reading the ID
        // back infers the same format
        assertEquals(expected(json.replace(body, "\"https://example.org/text.txt\"")), readBack(annotation));
    }

    /**
     * Checks that a motivation array is resolved to the first known motivation.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testMotivationArrayPicksFirstKnownPurpose() throws Exception {
        final String json = "{\"id\":\"https://example.org/anno/4\",\"type\":\"Annotation\","
                + "\"motivation\":[\"unknownPurpose\",\"painting\"],"
                + "\"body\":{\"id\":\"https://example.org/image.jpg\",\"type\":\"Image\"},"
                + TARGET_TAIL;
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(json);

        assertTrue(annotation instanceof PaintingAnnotation);
    }

    /**
     * Checks that a content state annotation keeps its {@code @context} URIs.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testContentStateKeepsContext() throws Exception {
        final String json = "{\"@context\":\"http://iiif.io/api/presentation/3/context.json\","
                + "\"id\":\"https://example.org/anno/5\",\"type\":\"Annotation\","
                + "\"motivation\":\"contentState\",\"target\":\"https://example.org/canvas\"}";
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(json);

        assertTrue(annotation instanceof ContentStateAnnotation);
        assertEquals(1, ((ContentStateAnnotation) annotation).getContexts().size());
        assertTrue(readBack(annotation).has("@context"));
    }

    /**
     * Checks that an annotation without an ID is rejected.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testMissingIDIsRejected() throws Exception {
        final String json = "{\"type\":\"Annotation\",\"motivation\":\"painting\","
                + TARGET_TAIL;

        try {
            IIIFJsonb.standard().type(Annotation.class).fromJson(json);
            fail("An annotation without an ID should be rejected");
        } catch (final IllegalArgumentException details) {
            assertEquals("An annotation requires an ID", details.getMessage());
        }
    }

    /**
     * Checks that an annotation with no known motivation is rejected.
     *
     * @throws Exception If the test JSON cannot be read
     */
    @Test
    public void testUnknownMotivationIsRejected() throws Exception {
        final String json = "{\"id\":\"https://example.org/anno/6\",\"type\":\"Annotation\","
                + "\"motivation\":\"notAMotivation\",\"target\":\"https://example.org/canvas\"}";

        try {
            IIIFJsonb.standard().type(Annotation.class).fromJson(json);
            fail("An annotation with an unknown motivation should be rejected");
        } catch (final JsonParsingException details) {
            assertEquals("An annotation requires a known motivation", details.getMessage());
        }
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
     * Writes an annotation with the standard configuration and reads it back as a tree.
     *
     * @param aAnnotation The annotation to write
     * @return The written annotation as a tree
     * @throws Exception If the annotation cannot be written
     */
    private static JsonTree readBack(final Annotation<?> aAnnotation) throws Exception {
        return TestJson.readTree(IIIFJsonb.standard().type(Annotation.class).toJson(aAnnotation));
    }
}
