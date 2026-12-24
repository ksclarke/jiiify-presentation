
package info.freelibrary.iiif.presentation.v3.services.image;

import java.util.Arrays;

/**
 * An Image API tile.
 */
public class Tile {

    /**
     * My tile height.
     */
    private int myHeight;

    /**
     * My scale factors; a tile made with the no-argument constructor has none until they're set.
     */
    private int[] myScaleFactors = new int[0];

    /**
     * My tile width.
     */
    private int myWidth;

    /**
     * Creates a new Image API tile.
     */
    public Tile() {
        // This constructor is intentionally empty
    }

    /**
     * Creates a new Image API tile.
     *
     * @param aTile A tile to copy
     */
    public Tile(final Tile aTile) {
        myScaleFactors = Arrays.copyOf(aTile.myScaleFactors, aTile.myScaleFactors.length);
        myHeight = aTile.myHeight;
        myWidth = aTile.myWidth;
    }

    /**
     * Creates a new Image API tile.
     *
     * @param aWidth A tile width
     * @param aHeight A tile height
     * @param aScaleFactorArray A tile's scale factors
     */
    public Tile(final int aWidth, final int aHeight, final int... aScaleFactorArray) {
        myScaleFactors = Arrays.copyOf(aScaleFactorArray, aScaleFactorArray.length);
        myHeight = aHeight;
        myWidth = aWidth;
    }

    /**
     * Creates a copy of this tile.
     *
     * @return A copy of this tile
     */
    public Tile copy() {
        return new Tile(this);
    }

    /**
     * Gets the tile's height.
     *
     * @return The tile height
     */
    public int getHeight() {
        return myHeight;
    }

    /**
     * Gets the tile's scale factors.
     *
     * @return The tile's scale factors
     */
    public int[] getScaleFactors() {
        return Arrays.copyOf(myScaleFactors, myScaleFactors.length);
    }

    /**
     * Gets the tile's width.
     *
     * @return A tile width
     */
    public int getWidth() {
        return myWidth;
    }

    /**
     * Sets the tile's height.
     *
     * @param aHeight A tile height
     * @return This tile
     */
    public Tile setHeight(final int aHeight) {
        myHeight = aHeight;
        return this;
    }

    /**
     * Sets the tile's scale factors.
     *
     * @param aScaleFactorArray A tile's scale factors
     * @return This tile
     */
    public Tile setScaleFactors(final int... aScaleFactorArray) {
        myScaleFactors = Arrays.copyOf(aScaleFactorArray, aScaleFactorArray.length);
        return this;
    }

    /**
     * Sets the tile's width.
     *
     * @param aWidth A tile width
     * @return This tile
     */
    public Tile setWidth(final int aWidth) {
        myWidth = aWidth;
        return this;
    }
}
