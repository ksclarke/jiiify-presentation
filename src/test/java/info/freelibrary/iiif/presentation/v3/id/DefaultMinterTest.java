
package info.freelibrary.iiif.presentation.v3.id;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.junit.Before;
import org.junit.Test;

import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.Stopwatch;

import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.CanvasResource;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;

/**
 * Tests the default minter implementation.
 */
public class DefaultMinterTest {

    /** The test logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultMinterTest.class, MessageCodes.BUNDLE);

    /** The maximum number of IDs minted. */
    private static final int MAX_NOID_COUNT = 1_500_625;

    /** The NOID at the end of an existing canvas ID. */
    private static final String EXISTING_NOID = "kfb9";

    /** The part of a canvas ID that comes before its NOID. */
    private static final String CANVAS_PATH = "/canvas-";

    /** The end of an existing canvas ID. */
    private static final String EXISTING_CANVAS = CANVAS_PATH + EXISTING_NOID;

    /** A manifest label. */
    private static final String LABEL = "Label";

    /** The ID pattern string. */
    private static final String NOID_PATTERN = "[0-9a-z]{4}";

    /** The test minter ID. */
    private String myManifestID;

    /** The test minter. */
    private Minter myMinter;

    /**
     * Sets up the testing environment.
     */
    @Before
    public final void setUp() {
        final String id = UUID.randomUUID().toString();
        final int index = id.indexOf('-');

        myManifestID = "https://example.org/iiif/" + id.substring(0, index);
        myMinter = MinterFactory.getMinter(myManifestID);
    }

    /**
     * Tests {@link DefaultMinter#getAnnotationID() getAnnotationID}.
     */
    @Test
    public final void testGetAnnotationID() {
        final String pattern = myManifestID + "/annotations/anno-" + NOID_PATTERN;
        final String id = myMinter.getAnnotationID();

        assertTrue(Pattern.compile(pattern).matcher(id).matches());
    }

    /**
     * Tests {@link DefaultMinter#getAnnotationPageID(CanvasResource) getAnnotationPageID}.
     */
    @Test
    public final void testGetAnnotationPageID() {
        final Canvas canvas = new Canvas(myManifestID + "/canvas-x1x0");
        final String pattern = myManifestID + "/canvas-x1x0/anno-page-" + NOID_PATTERN;
        final String id = myMinter.getAnnotationPageID(canvas);

        assertTrue(Pattern.compile(pattern).matcher(id).matches());
    }

    /**
     * Tests {@link DefaultMinter#getCanvasID() getCanvasID}.
     */
    @Test
    public final void testGetCanvasID() {
        final String pattern = myManifestID + CANVAS_PATH + NOID_PATTERN;
        final String id = myMinter.getCanvasID();

        assertTrue(Pattern.compile(pattern).matcher(id).matches());
    }

    /**
     * Tests {@link DefaultMinter#getManifestID() getManifestID}.
     */
    @Test
    public final void testGetManifestID() {
        assertEquals(myManifestID, myMinter.getManifestID());
    }

    /**
     * Tests {@link DefaultMinter#getRangeID() getRangeID}.
     */
    @Test
    public final void testGetRangeID() {
        final String pattern = myManifestID + "/range-" + NOID_PATTERN;
        final String id = myMinter.getRangeID();

        assertTrue(Pattern.compile(pattern).matcher(id).matches());
    }

    /**
     * Tests that the default minter's iterator can iterate.
     */
    @Test
    public final void testIteratorHasNext() {
        final Stopwatch stopwatch = new Stopwatch().start();
        final Set<String> ids = new HashSet<>();

        while (myMinter.hasNext()) {
            final String id = myMinter.getCanvasID();

            if (!ids.add(id)) {
                fail(LOGGER.getMessage(MessageCodes.JPA_108, id, ids.size()));
            }
        }

        assertEquals(MAX_NOID_COUNT, ids.size());
        LOGGER.debug(MessageCodes.JPA_104, stopwatch.stop().getSeconds());
    }

    /**
     * Tests the constructor that takes a manifest.
     */
    @Test
    public final void testManifestConstructor() {
        final String id = myManifestID + EXISTING_CANVAS;
        final Manifest manifest = new Manifest(myManifestID, new Label(LABEL));
        final Minter minter = MinterFactory.getMinter(manifest.setCanvases(new Canvas(id)));

        int counter = 0;

        while (minter.hasNext()) {
            minter.getCanvasID();
            counter++;
        }

        // Should have one less than the max because our manifest has one ID already in it
        assertEquals(MAX_NOID_COUNT - 1, counter);
        assertEquals(0, minter.remaining());
    }

    /**
     * Tests that a minter that has minted every NOID throws an exception, instead of returning a duplicate.
     */
    @Test
    public final void testRunsOutOfNoids() {
        while (myMinter.hasNext()) {
            myMinter.getRangeID();
        }

        assertThrows(MintingException.class, myMinter::getRangeID);
    }

    /**
     * Tests that two minters mint their NOIDs in different orders.
     */
    @Test
    public final void testMintersUseDifferentOrders() {
        final Minter otherMinter = MinterFactory.getMinter(myManifestID + "/other");
        final List<String> noids = new ArrayList<>();
        final List<String> otherNoids = new ArrayList<>();

        for (int index = 0; index < 10; index++) {
            noids.add(getNoid(myMinter.getCanvasID()));
            otherNoids.add(getNoid(otherMinter.getCanvasID()));
        }

        assertNotEquals(noids, otherNoids);
    }

    /**
     * Tests that a NOID at the end of an ID the manifest already uses isn't used again, even in another kind of ID.
     */
    @Test
    public final void testExistingNoidIsNotReused() {
        final Manifest manifest = new Manifest(myManifestID, new Label(LABEL));
        final Minter minter = MinterFactory.getMinter(manifest.setCanvases(new Canvas(myManifestID + EXISTING_CANVAS)));

        int counter = 0;

        while (minter.hasNext()) {
            assertNotEquals(EXISTING_NOID, getNoid(minter.getRangeID()));
            counter++;
        }

        assertEquals(MAX_NOID_COUNT - 1, counter);
    }

    /**
     * Tests that a NOID at the end of an annotation body ID the manifest already uses counts as used.
     */
    @Test
    public final void testExistingBodyNoidIsUsed() {
        final String canvasID = myManifestID + EXISTING_CANVAS;
        final String annotationID = canvasID + "/annotations/anno-1";
        final PaintingAnnotation annotation =
                new PaintingAnnotation(annotationID, new Target(canvasID)).setBodyID(annotationID + "/body-b0dy");
        final AnnotationPage<PaintingAnnotation> page = new AnnotationPage<>(canvasID + "/anno-page-1");
        final Canvas canvas = new Canvas(canvasID).setPaintingPages(page.setAnnotations(annotation));
        final Minter minter = MinterFactory.getMinter(new Manifest(myManifestID, new Label(LABEL)).setCanvases(canvas));

        // The canvas ID and the body ID each end with a NOID; the page and annotation IDs don't
        assertEquals(MAX_NOID_COUNT - 2, minter.remaining());
    }

    /**
     * Tests that an ID that doesn't end with something that could be a NOID doesn't use up a NOID.
     */
    @Test
    public final void testNonNoidIDIsIgnored() {
        final Manifest manifest = new Manifest(myManifestID, new Label(LABEL));
        final Canvas canvas = new Canvas(myManifestID + CANVAS_PATH + "1");
        final Minter minter = MinterFactory.getMinter(manifest.setCanvases(canvas));

        assertEquals(MAX_NOID_COUNT, minter.remaining());
    }

    /**
     * Tests that running out of NOIDs while minting an annotation body ID says so.
     */
    @Test
    public final void testRunsOutOfBodyIDs() {
        while (myMinter.hasNext()) {
            myMinter.getCanvasID();
        }

        final MintingException details =
                assertThrows(MintingException.class, () -> myMinter.getAnnotationBodyID(myManifestID + "/anno-1"));

        assertTrue(details.getMessage().contains("annotation body"));
    }

    /**
     * Tests size() of the minter.
     */
    @Test
    public final void testSize() {
        assertEquals(MAX_NOID_COUNT, myMinter.size());
    }

    /**
     * Gets the NOID from the end of a minted ID.
     *
     * @param aID A minted ID
     * @return The NOID at the end of the ID
     */
    private static String getNoid(final String aID) {
        return aID.substring(aID.lastIndexOf('-') + 1);
    }
}
