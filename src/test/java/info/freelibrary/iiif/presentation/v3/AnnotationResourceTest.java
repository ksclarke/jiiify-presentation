
package info.freelibrary.iiif.presentation.v3;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import info.freelibrary.json.Json;
import info.freelibrary.json.JsonObject;
import info.freelibrary.util.StringUtils;

import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.InvalidBehaviorException;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ManifestBehavior;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ResourceBehavior;
import info.freelibrary.iiif.presentation.v3.jsonb.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;

/**
 * An annotation page for testing.
 */
public class AnnotationResourceTest extends AbstractTest {

    /**
     * An annotation page serialization.
     */
    private static final File ANNOTATION_PAGE = new File(TestUtils.TEST_DIR, "annotation-page-with-context.json");

    /** The name of the running test. */
    @Rule
    public TestName myTestName = new TestName();

    /**
     * A unique ID for use in the tests.
     */
    private String myID;

    /**
     * Sets up the testing environment.
     */
    @Before
    public void setUp() {
        myID = "https://" + UUID.randomUUID().toString();
    }

    /**
     * Tests constructing an annotation page.
     */
    @Test
    public void testAnnotationPageStringId() {
        assertEquals(myID, new AnnotationPage<PaintingAnnotation>(myID).getID());
    }

    /**
     * Tests that the deserialization and serialization of a stand-alone annotation page doesn't include a context URI
     * if there isn't one in the incoming JSON.
     *
     * @throws IOException If the test fixtures cannot be read
     */
    @Test
    public void testAnnotationPageToString() throws IOException {
        final JsonObject json = Json.parse(StringUtils.read(ANNOTATION_PAGE)).asObject();
        final AnnotationPage<?> page;

        json.remove(JsonKeys.CONTEXT); // Confirm this isn't added if it isn't present
        page = IIIFJsonb.standard().type(AnnotationPage.class).fromJson(json.toString());

        TestUtils.assertEquals(myTestName, json.toString(), page.toString());
    }

    /**
     * Tests the deserialization and serialization of a stand-alone annotation page.
     *
     * @throws IOException If the test fixtures cannot be read
     */
    @Test
    public void testExternalAnnotationPageToString() throws IOException {
        final String expected = StringUtils.read(ANNOTATION_PAGE);
        final String found = IIIFJsonb.standard().type(AnnotationPage.class).fromJson(expected).toString();

        TestUtils.assertEquals(myTestName, expected, found);
    }

    /**
     * Test setting annotation page behaviors.
     */
    @Test
    public final void testSetBehaviors() {
        assertEquals(1, new AnnotationPage<PaintingAnnotation>(myID).setBehaviors(ResourceBehavior.HIDDEN)
                .getBehaviors().size());
    }

    /**
     * Test setting disallowed annotation page behaviors.
     */
    @Test(expected = InvalidBehaviorException.class)
    public final void testSetDisallowedBehaviors() {
        new AnnotationPage<PaintingAnnotation>(myID).setBehaviors(ManifestBehavior.AUTO_ADVANCE);
    }

}
