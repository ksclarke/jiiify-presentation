
package info.freelibrary.iiif.presentation.v3;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.format;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.id.Minter;
import info.freelibrary.iiif.presentation.v3.id.MinterFactory;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;
import info.freelibrary.util.StringUtils;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Tests of {@link PlaceholderCanvas}.
 */
public class PlaceholderCanvasTest extends AbstractTest {

    /** A file name pattern for test fixtures. */
    private static final String FILE = "{}-placeholder.json";

    /** A constant for HTTPS. */
    private static final String HTTPS = "https://";

    /** A label pattern for testing. */
    private static final String LABEL = "My label for '{}'";

    /** A template for canvas IDs. */
    private static final String NOID_PATTERN = "/canvas-[a-z0-9]{4}";

    /** A {@code MediaFragmentSelector} to use in testing. */
    private static final String SELECTOR = "xywh=0,0,100,100";

    /** The name of the test currently being run. */
    @Rule
    public final TestName myTestName = new TestName();

    /** The test ID. */
    private String myID;

    /** An ID minter. */
    private Minter myMinter;

    /**
     * Sets up the testing environment.
     */
    @Before
    public final void setUp() {
        myID = HTTPS + UUID.randomUUID().toString();
        myMinter = MinterFactory.getMinter(myID);
    }

    /**
     * Tests reading placeholder canvas from string.
     *
     * @throws IOException If there is trouble reading the test fixture
     */
    @Test
    public final void testCanvasFromString() throws IOException {
        final String expected = getFixture(Canvas.class);
        final Canvas canvas = IIIFJsonb.standard().type(Canvas.class).fromJson(expected);
        final String found = IIIFJsonb.standard().type(Canvas.class).toJson(canvas);

        TestUtils.assertEquals(myTestName, expected, found);
    }

    /**
     * Tests reading placeholder canvas from string.
     *
     * @throws IOException If there is trouble reading the test fixture
     */
    @Test
    public final void testCollectionFromString() throws IOException {
        final String expected = getFixture(Collection.class);
        final Collection collection = IIIFJsonb.standard().type(Collection.class).fromJson(expected);
        final String found = IIIFJsonb.standard().type(Collection.class).toJson(collection);

        TestUtils.assertEquals(myTestName, expected, found);
    }

    /**
     * Tests reading placeholder canvas from string.
     *
     * @throws IOException If there is trouble reading the test fixture
     */
    @Test
    public final void testManifestFromString() throws IOException {
        final String expected = getFixture(Manifest.class);
        final Manifest manifest = IIIFJsonb.standard().type(Manifest.class).fromJson(expected);
        final String found = IIIFJsonb.standard().type(Manifest.class).toJson(manifest);

        TestUtils.assertEquals(myTestName, expected, found);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(boolean, ContentResource...)}.
     */
    @Test
    public final void testPaintWithChoiceContentResource() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkPaintingPages(canvas.paintWith(true, new TextContent(myID)), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(boolean, List)}.
     */
    @Test
    public final void testPaintWithChoiceContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkPaintingPages(canvas.paintWith(true, List.of(new TextContent(myID))), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(ContentResource...)}.
     */
    @Test
    public final void testPaintWithContentResource() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkPaintingPages(canvas.paintWith(new TextContent(myID)), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(List)}.
     */
    @Test
    public final void testPaintWithContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkPaintingPages(canvas.paintWith(List.of(new TextContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(String, boolean, List)}.
     */
    @Test
    public final void testPaintWithRegionChoiceContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(SELECTOR, true, List.of(new ImageContent(myID))), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(String, boolean, ContentResource...)}.
     */
    @Test
    public final void testPaintWithRegionChoiceContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(SELECTOR, true, new ImageContent(myID)), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(String, List)}.
     */
    @Test
    public final void testPaintWithRegionContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(SELECTOR, List.of(new ImageContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(String, ContentResource...)}.
     */
    @Test
    public final void testPaintWithRegionContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(SELECTOR, new ImageContent(myID)), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(MediaFragmentSelector, boolean, List)}.
     */
    @Test
    public final void testPaintWithSelectorChoiceContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(selector, false, List.of(new ImageContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(MediaFragmentSelector, boolean, ContentResource...)}.
     */
    @Test
    public final void testPaintWithSelectorChoiceContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(selector, false, new ImageContent(myID)), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(MediaFragmentSelector, List)}.
     */
    @Test
    public final void testPaintWithSelectorContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(selector, List.of(new ImageContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#paintWith(MediaFragmentSelector, ContentResource...)}.
     */
    @Test
    public final void testPaintWithSelectorContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkPaintingPages(canvas.paintWith(selector, new ImageContent(myID)), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#PlaceholderCanvas(String) PlaceholderCanvas}.
     */
    @Test
    public final void testPlaceholderCanvasID() {
        assertEquals(myID, new PlaceholderCanvas(myID).getID());
    }

    /**
     * Tests {@link PlaceholderCanvas#PlaceholderCanvas(Minter) PlaceholderCanvas}.
     */
    @Test
    public final void testPlaceholderCanvasMinter() {
        final String id = HTTPS + UUID.randomUUID().toString();
        final Minter minter = MinterFactory.getMinter(id);
        final PlaceholderCanvas canvas = new PlaceholderCanvas(minter);

        assertTrue(Pattern.compile(id + NOID_PATTERN).matcher(canvas.getID()).matches());
    }

    /**
     * Tests {@link PlaceholderCanvas#PlaceholderCanvas(Minter, Label) PlaceholderCanvas}.
     */
    @Test
    public final void testPlaceholderCanvasMinterLabel() {
        final String id = HTTPS + UUID.randomUUID().toString();
        final Minter minter = MinterFactory.getMinter(id);
        final Label label = new Label(StringUtils.format(LABEL, id));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(minter, label);

        assertTrue(Pattern.compile(id + NOID_PATTERN).matcher(canvas.getID()).matches());
    }

    /**
     * Tests {@link PlaceholderCanvas#PlaceholderCanvas(String, Label) PlaceholderCanvas}.
     */
    @Test
    public final void testPlaceholderCanvasURILabel() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myID, label);

        assertEquals(myID, canvas.getID());
        assertOptEquals(label, canvas.getLabel());
    }

    /**
     * Tests reading placeholder canvas from string.
     *
     * @throws IOException If there is trouble reading the test fixture
     */
    @Test
    public final void testRangeFromString() throws IOException {
        final String expected = getFixture(Range.class);
        final Range range = IIIFJsonb.standard().type(Range.class).fromJson(expected);
        final String found = IIIFJsonb.standard().type(Range.class).toJson(range);

        TestUtils.assertEquals(myTestName, expected, found);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(boolean, List)}.
     */
    @Test
    public final void testSupplementWithChoiceContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkSupplementingPages(canvas.supplementWith(true, List.of(new TextContent(myID))), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(boolean, ContentResource...)}.
     */
    @Test
    public final void testSupplementWithChoiceContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkSupplementingPages(canvas.supplementWith(true, new TextContent(myID)), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(List)}.
     */
    @Test
    public final void testSupplementWithContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkSupplementingPages(canvas.supplementWith(List.of(new TextContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(ContentResource...)}.
     */
    @Test
    public final void testSupplementWithContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        checkSupplementingPages(canvas.supplementWith(new TextContent(myID)), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(String, boolean, List)}.
     */
    @Test
    public final void testSupplementWithRegionChoiceContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(SELECTOR, true, List.of(new TextContent(myID))), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(String, boolean, ContentResource...)}.
     */
    @Test
    public final void testSupplementWithRegionChoiceContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(SELECTOR, true, new TextContent(myID)), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(String, List)}.
     */
    @Test
    public final void testSupplementWithRegionContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(SELECTOR, List.of(new TextContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(String, ContentResource...)}.
     */
    @Test
    public final void testSupplementWithRegionContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(SELECTOR, new TextContent(myID)), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(MediaFragmentSelector, boolean, List)}.
     */
    @Test
    public final void testSupplementWithSelectorChoiceContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(selector, true, List.of(new TextContent(myID))), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(MediaFragmentSelector, boolean, ContentResource...)}.
     */
    @Test
    public final void testSupplementWithSelectorChoiceContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(selector, true, new TextContent(myID)), true);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(MediaFragmentSelector, List)}.
     */
    @Test
    public final void testSupplementWithSelectorContentResourceList() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(selector, List.of(new TextContent(myID))), false);
    }

    /**
     * Tests {@link PlaceholderCanvas#supplementWith(MediaFragmentSelector, ContentResource...)}.
     */
    @Test
    public final void testSupplementWithSelectorContentResources() {
        final Label label = new Label(StringUtils.format(LABEL, myID));
        final PlaceholderCanvas canvas = new PlaceholderCanvas(myMinter, label);
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);

        canvas.setWidthHeight(200, 200);
        checkSupplementingPages(canvas.supplementWith(selector, new TextContent(myID)), false);
    }

    /**
     * Checks the placeholder canvas' painting pages.
     *
     * @param aCanvas A placeholder canvas to check
     * @param aChoice Whether the annotation bodies are a choice
     */
    private void checkPaintingPages(final PlaceholderCanvas aCanvas, final boolean aChoice) {
        final List<AnnotationPage<PaintingAnnotation>> pages = aCanvas.getPaintingPages();
        final List<PaintingAnnotation> annotations;

        assertEquals(1, pages.size());
        annotations = pages.getFirst().getAnnotations();
        assertEquals(1, annotations.size());
        assertEquals(aChoice, annotations.getFirst().bodyHasChoice());
    }

    /**
     * Checks the placeholder canvas' supplementing pages.
     *
     * @param aCanvas A placeholder canvas to check
     * @param aChoice Whether the annotation bodies are a choice
     */
    private void checkSupplementingPages(final PlaceholderCanvas aCanvas, final boolean aChoice) {
        final List<AnnotationPage<SupplementingAnnotation>> pages = aCanvas.getSupplementingPages();
        final List<SupplementingAnnotation> annotations;

        assertEquals(1, pages.size());
        annotations = pages.getFirst().getAnnotations();
        assertEquals(1, annotations.size());
        assertEquals(aChoice, annotations.getFirst().bodyHasChoice());
    }

    /**
     * Gets the test fixture.
     *
     * @param aClass The class whose (de)serialization is being testing.
     * @return A JSON string
     * @throws IOException If there is trouble reading the test fixture
     */
    private String getFixture(final Class<?> aClass) throws IOException {
        final String className = aClass.getSimpleName().toLowerCase(Locale.US);
        return format(TestUtils.read(new File(TestUtils.TEST_DIR, StringUtils.format(FILE, className))));
    }
}
