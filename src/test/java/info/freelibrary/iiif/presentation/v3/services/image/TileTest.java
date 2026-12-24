package info.freelibrary.iiif.presentation.v3.services.image;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Tests the Image API tile.
 */
public class TileTest {

    /**
     * Tests that a tile made with the no-argument constructor has no scale factors.
     */
    @Test
    public final void testNoScaleFactors() {
        assertEquals(0, new Tile().getScaleFactors().length);
    }

    /**
     * Tests that a tile made with the no-argument constructor can be copied.
     */
    @Test
    public final void testCopyEmptyTile() {
        final Tile copy = new Tile().setWidth(512).copy();

        assertEquals(512, copy.getWidth());
        assertEquals(0, copy.getScaleFactors().length);
    }

    /**
     * Tests that a copy's scale factors are its own.
     */
    @Test
    public final void testCopyScaleFactors() {
        final Tile tile = new Tile(512, 512, 1, 2, 4);
        final Tile copy = tile.copy();

        tile.setScaleFactors(8);
        assertArrayEquals(new int[] { 1, 2, 4 }, copy.getScaleFactors());
    }
}
