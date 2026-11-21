package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import org.junit.Test;

import java.io.IOException;

/**
 * Tests the known equivalences used by cookbook fixture comparisons.
 */
public class JsonEquivalenceTest {
    /** A language JSON string. */
    private static final String EN_LANG = "{\"language\":\"en\"}";

    /** A first page reference. */
    private static final String FIRST_PAGE = "{\"first\":\"https://example.org/page\"}";

    /** A selector JSON string. */
    private static final String FRAGMENT_SEL = "{\"type\":\"FragmentSelector\",\"value\":\"xywh=1,2,3,4\"}";

    /** A selector with conformsTo JSON string. */
    private static final String CONFORMS_URI = "\"http://www.w3.org/TR/media-frags/\",\"value\":\"xywh=1,2,3,4\"}";

    /** A selector with conformsTo JSON string. */
    private static final String CONFORMS_PREFIX = "{\"type\":\"FragmentSelector\",\"conformsTo\":";

    /** A selector with conformsTo JSON string. */
    private static final String CONFORMS_SEL = CONFORMS_PREFIX + CONFORMS_URI;

    /**
     * Checks that a single value and a one-element array containing it are equivalent.
     *
     * @throws IOException If a test tree cannot be parsed
     */
    @Test
    public void testSingleValueAndArray() throws IOException {
        assertTrue(JsonEquivalence.equivalent(tree(EN_LANG), tree("{\"language\":[\"en\"]}")));
        assertFalse(JsonEquivalence.equivalent(tree(EN_LANG), tree("{\"language\":[\"en\",\"fr\"]}")));
    }

    /**
     * Checks that the single value and array allowance only applies to the known keys.
     *
     * @throws IOException If a test tree cannot be parsed
     */
    @Test
    public void testSingleValueAndArrayIsLimitedToKnownKeys() throws IOException {
        final String motivation = "{\"motivation\":[\"contentState\"]}";
        final String context = "{\"@context\":\"http://iiif.io/api/presentation/3/context.json\"}";
        final String contextArray = "{\"@context\":[\"http://iiif.io/api/presentation/3/context.json\"]}";

        assertTrue(JsonEquivalence.equivalent(tree(motivation), tree("{\"motivation\":\"contentState\"}")));
        assertTrue(JsonEquivalence.equivalent(tree(context), tree(contextArray)));
        assertFalse(JsonEquivalence.equivalent(tree("{\"target\":\"https://example.org/canvas\"}"),
                tree("{\"target\":[\"https://example.org/canvas\"]}")));
        assertFalse(JsonEquivalence.equivalent(tree("{\"body\":{\"id\":\"https://example.org/a\"," +
                "\"type\":\"Image\"}}"), tree("{\"body\":[{\"id\":\"https://example.org/a\",\"type\":\"Image\"}]}")));
        assertFalse(JsonEquivalence.equivalent(tree("\"https://example.org/a\""), tree("[\"https://example.org/a\"]")));
    }

    /**
     * Checks that first and last references accept their string and object forms.
     *
     * @throws IOException If a test tree cannot be parsed
     */
    @Test
    public void testFirstAndLastStringReferences() throws IOException {
        final String firstRef = "{\"first\":{\"id\":\"https://example.org/page\",\"type\":\"AnnotationPage\"}}";
        final String lastRef = "{\"last\":{\"id\":\"https://example.org/page\",\"type\":\"AnnotationPage\"}}";

        assertTrue(JsonEquivalence.equivalent(tree(FIRST_PAGE), tree(firstRef)));
        assertTrue(JsonEquivalence.equivalent(tree(lastRef), tree("{\"last\":\"https://example.org/page\"}")));
    }

    /**
     * Checks that string references do not hide a different ID, extra fields, or other field contexts.
     *
     * @throws IOException If a test tree cannot be parsed
     */
    @Test
    public void testStringReferenceAllowanceIsNarrow() throws IOException {
        final String otherFirst = "{\"first\":{\"id\":\"https://example.org/other\",\"type\":\"AnnotationPage\"}}";
        final String labelFirst = "{\"first\":{\"id\":\"https://example.org/page\",\"type\":" +
                "\"AnnotationPage\",\"label\":\"Page\"}}";
        final String itemRef = "{\"item\":{\"id\":\"https://example.org/page\",\"type\":\"AnnotationPage\"}}";

        assertFalse(JsonEquivalence.equivalent(tree(FIRST_PAGE), tree(otherFirst)));
        assertFalse(JsonEquivalence.equivalent(tree(FIRST_PAGE), tree(labelFirst)));
        assertFalse(JsonEquivalence.equivalent(tree("{\"item\":\"https://example.org/page\"}"), tree(itemRef)));
    }

    /**
     * Checks that the media-fragment specification URI is accepted as an omitted FragmentSelector default.
     *
     * @throws IOException If a test tree cannot be parsed
     */
    @Test
    public void testDefaultMediaFragmentConformsTo() throws IOException {
        assertTrue(JsonEquivalence.equivalent(tree(FRAGMENT_SEL), tree(CONFORMS_SEL)));
        assertTrue(JsonEquivalence.equivalent(tree(CONFORMS_SEL), tree(FRAGMENT_SEL)));
    }

    /**
     * Checks that other conformsTo values and other selector types are not normalized away.
     *
     * @throws IOException If a test tree cannot be parsed
     */
    @Test
    public void testDefaultMediaFragmentAllowanceIsNarrow() throws IOException {
        final String otherSpec = "{\"type\":\"FragmentSelector\",\"conformsTo\":\"https://example.org/spec\"," +
                "\"value\":\"xywh=1,2,3,4\"}";
        final String otherType = "{\"type\":\"OtherSelector\",\"conformsTo\":" +
                CONFORMS_URI;
        final String extraFields = CONFORMS_PREFIX +
                "\"http://www.w3.org/TR/media-frags/\",\"extra\":true,\"value\":\"xywh=1,2,3,4\"}";

        assertFalse(JsonEquivalence.equivalent(tree(FRAGMENT_SEL), tree(otherSpec)));
        assertFalse(JsonEquivalence.equivalent(tree("{\"type\":\"OtherSelector\",\"value\":\"xywh=1,2,3,4\"}"),
                tree(otherType)));
        assertFalse(JsonEquivalence.equivalent(tree(FRAGMENT_SEL), tree(extraFields)));
    }

    /**
     * Parses a JSON tree for a test.
     *
     * @param aJson The JSON string
     * @return The parsed tree
     * @throws IOException If the JSON cannot be parsed
     */
    private static JsonNode tree(final String aJson) throws IOException {
        return JSON.readTree(aJson);
    }
}
