
package info.freelibrary.iiif.presentation.v3.id;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;

/**
 * Tests that a minter of a user's own, rather than one from {@link MinterFactory}, can be passed to the constructors
 * that take a minter.
 */
public class CustomMinterTest {

    /** The ID that the test minter gives everything. */
    private static final String MINTED_ID = AltMinter.class.getSimpleName();

    /**
     * Tests that a canvas, and an annotation page made with the canvas, get their IDs from a custom minter.
     */
    @Test
    public final void testCanvasUsesCustomMinter() {
        final Minter minter = new AltMinter("https://example.org/manifest");
        final Canvas canvas = new Canvas(minter);
        final AnnotationPage<PaintingAnnotation> page = new AnnotationPage<>(minter, canvas);

        assertEquals(MINTED_ID, canvas.getID());
        assertSame(minter, canvas.getMinter().orElseThrow());
        assertEquals(MINTED_ID, page.getID());
    }
}
