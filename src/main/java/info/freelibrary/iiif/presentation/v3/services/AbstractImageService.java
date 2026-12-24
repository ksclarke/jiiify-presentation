
package info.freelibrary.iiif.presentation.v3.services;

import static java.util.stream.Collectors.toCollection;

import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.ImageAPI;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.warnings.JDK;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Abstract base class for image services.
 */
abstract class AbstractImageService<T extends AbstractImageService<T>> extends AbstractService<T> {

    /** The logger for image services. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractImageService.class, MessageCodes.BUNDLE);

    /** The image service's formats. */
    private List<Format> myFormats;

    /** My height. */
    private int myHeight;

    /** Whether this service has a protocol set. */
    private boolean myProtocolIsSet;

    /** The image service's qualities. */
    private List<Quality> myQualities;

    /** The image service's sizes. */
    private List<Size> mySizes;

    /** The image service's tiles. */
    private List<Tile> myTiles;

    /** My width. */
    private int myWidth;

    /**
     * Creates an empty image service, for a subclass to fill in.
     */
    protected AbstractImageService() {
        super();
    }

    /**
     * Creates a new image service.
     *
     * @param aProfile An image service profile
     * @param aID The ID of the service
     * @param aType The type of the service
     */
    protected AbstractImageService(final String aID, final String aType, final ImageService.Profile aProfile) {
        super(aID, aType, aProfile);
    }

    /**
     * Gets extra image formats.
     *
     * @return The service's extra image formats
     */
    public List<Format> getExtraFormats() {
        if (myFormats == null) {
            myFormats = new ArrayList<>();
        }

        return myFormats;
    }

    /**
     * Gets extra image qualities.
     *
     * @return The service's extra image qualities
     */
    public List<Quality> getExtraQualities() {
        if (myQualities == null) {
            myQualities = new ArrayList<>();
        }

        return myQualities;
    }

    /**
     * Gets the image service's height, if it has one.
     *
     * @return The image service's height, or an empty optional if it hasn't been set
     */
    public OptionalInt getHeight() {
        return myHeight == 0 ? OptionalInt.empty() : OptionalInt.of(myHeight);
    }

    /**
     * Gets the image service protocol if it's been set.
     *
     * @return The service's optional protocol if it's been set; else, an empty optional
     */
    public Optional<String> getProtocol() {
        return myProtocolIsSet ? Optional.of(ImageAPI.DEFAULT_PROTOCOL) : Optional.empty();
    }

    /**
     * Gets the image service's sizes.
     *
     * @return The image service sizes
     */
    public List<Size> getSizes() {
        if (mySizes == null) {
            mySizes = new ArrayList<>();
        }

        return mySizes;
    }

    /**
     * Gets the image service's tiles.
     *
     * @return The image service tiles
     */
    public List<Tile> getTiles() {
        if (myTiles == null) {
            myTiles = new ArrayList<>();
        }

        return myTiles;
    }

    /**
     * Gets the service image's width, if it has one.
     *
     * @return The service image's width, or an empty optional if it hasn't been set
     */
    public OptionalInt getWidth() {
        return myWidth == 0 ? OptionalInt.empty() : OptionalInt.of(myWidth);
    }

    /**
     * Sets the image service's extra formats.
     *
     * @param aFormatArray An array of extra formats
     * @return This service
     */
    public T setExtraFormats(final Format... aFormatArray) {
        return setExtraFormats(Arrays.asList(aFormatArray));
    }

    /**
     * Sets the image service's extra formats.
     *
     * @param aFormatList A list of extra formats
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setExtraFormats(final List<Format> aFormatList) {
        myFormats = aFormatList;
        return (T) this;
    }

    /**
     * Sets the image service's extra qualities.
     *
     * @param aQualityList A list of extra qualities
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setExtraQualities(final List<Quality> aQualityList) {
        myQualities = aQualityList;
        return (T) this;
    }

    /**
     * Sets the image service's extra qualities.
     *
     * @param aQualityArray An array of extra qualities
     * @return This service
     */
    public T setExtraQualities(final Quality... aQualityArray) {
        return setExtraQualities(Arrays.asList(aQualityArray));
    }

    /**
     * Sets the image service's height. A height of 0 removes it.
     *
     * @param aHeight A height
     * @return This image service
     * @throws IllegalArgumentException If the height is negative
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setHeight(final int aHeight) {
        myHeight = checkDimension(JsonKeys.HEIGHT, aHeight);
        return (T) this;
    }

    /**
     * Sets whether the protocol should be included in the output JSON.
     *
     * @param aSetValue Whether the protocol should be serialized
     * @return The image service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setProtocol(final boolean aSetValue) {
        myProtocolIsSet = aSetValue;
        return (T) this;
    }

    /**
     * Sets the image service's sizes.
     *
     * @param aSizeList A list of sizes
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setSizes(final List<Size> aSizeList) {
        mySizes = aSizeList;
        return (T) this;
    }

    /**
     * Sets the service's sizes from an array of sizes.
     *
     * @param aSizeArray A list of sizes for the service
     * @return This image service
     */
    public T setSizes(final Size... aSizeArray) {
        return setSizes(Arrays.asList(aSizeArray));
    }

    /**
     * Sets the service's tiles from a list of tiles.
     *
     * @param aTileList A list of tiles for the service
     * @return This image service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setTiles(final List<Tile> aTileList) {
        myTiles = aTileList;
        return (T) this;
    }

    /**
     * Sets the service's tiles from an array of tiles.
     *
     * @param aTileArray An array of tiles for the service
     * @return This image service
     */
    public T setTiles(final Tile... aTileArray) {
        return setTiles(Arrays.asList(aTileArray));
    }

    /**
     * Sets the service image's width. A width of 0 removes it.
     *
     * @param aWidth A width
     * @return This image service
     * @throws IllegalArgumentException If the width is negative
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setWidth(final int aWidth) {
        myWidth = checkDimension(JsonKeys.WIDTH, aWidth);
        return (T) this;
    }

    /**
     * Checks that a width or height isn't negative.
     *
     * @param aName The dimension's name
     * @param aValue The dimension's value
     * @return The dimension's value
     * @throws IllegalArgumentException If the value is negative
     */
    private static int checkDimension(final String aName, final int aValue) {
        if (aValue < 0) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_207, aName, aValue));
        }

        return aValue;
    }

    /**
     * Copies the values of this image service to the supplied image service.
     *
     * @param aService The image service to copy to
     */
    protected void copyTo(final AbstractImageService<T> aService) {
        super.copyTo(aService);

        aService.myProtocolIsSet = myProtocolIsSet;
        aService.myWidth = myWidth;
        aService.myHeight = myHeight;

        if (myFormats != null) {
            aService.myFormats = new ArrayList<>(myFormats); // Format(s) are immutable
        }

        if (myQualities != null) {
            aService.myQualities = new ArrayList<>(myQualities); // Quality(s) are immutable
        }

        if (mySizes != null) {
            aService.mySizes = mySizes.stream().map(Size::copy).collect(toCollection(ArrayList::new));
        }

        if (myTiles != null) {
            aService.myTiles = myTiles.stream().map(Tile::copy).collect(toCollection(ArrayList::new));
        }
    }
}
