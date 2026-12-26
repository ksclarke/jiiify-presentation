
package info.freelibrary.iiif.presentation.v3.services;

import static java.util.stream.Collectors.toCollection;

import info.freelibrary.iiif.presentation.v3.services.image.Feature;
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
import java.util.OptionalLong;

/**
 * Abstract base class for image services.
 */
abstract class AbstractImageService<T extends AbstractImageService<T>> extends AbstractService<T> {

    /** The logger for image services. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractImageService.class, MessageCodes.BUNDLE);

    /** The image service's extra features. */
    private List<Feature> myFeatures;

    /** The image service's formats. */
    private List<Format> myFormats;

    /** My height. */
    private int myHeight;

    /** The largest area the service returns, or 0 if it isn't set. */
    private long myMaxArea;

    /** The largest height the service returns, or 0 if it isn't set. */
    private int myMaxHeight;

    /** The largest width the service returns, or 0 if it isn't set. */
    private int myMaxWidth;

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
     * Gets the image service's extra features: those it supports beyond its compliance level.
     *
     * @return The service's extra features
     */
    public List<Feature> getExtraFeatures() {
        if (myFeatures == null) {
            myFeatures = new ArrayList<>();
        }

        return myFeatures;
    }

    /**
     * Gets the largest area, in pixels, that the image service returns, if it has one.
     *
     * @return The service's largest area, or an empty optional if it hasn't been set
     */
    public OptionalLong getMaxArea() {
        return myMaxArea == 0 ? OptionalLong.empty() : OptionalLong.of(myMaxArea);
    }

    /**
     * Gets the largest height that the image service returns, if it has one.
     *
     * @return The service's largest height, or an empty optional if it hasn't been set
     */
    public OptionalInt getMaxHeight() {
        return myMaxHeight == 0 ? OptionalInt.empty() : OptionalInt.of(myMaxHeight);
    }

    /**
     * Gets the largest width that the image service returns, if it has one.
     *
     * @return The service's largest width, or an empty optional if it hasn't been set
     */
    public OptionalInt getMaxWidth() {
        return myMaxWidth == 0 ? OptionalInt.empty() : OptionalInt.of(myMaxWidth);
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
     * Sets the image service's extra features, replacing any it already has.
     *
     * @param aFeatureList A list of extra features
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setExtraFeatures(final List<Feature> aFeatureList) {
        myFeatures = new ArrayList<>(aFeatureList);
        return (T) this;
    }

    /**
     * Sets the image service's extra features, replacing any it already has.
     *
     * @param aFeatureArray An array of extra features
     * @return This service
     */
    public T setExtraFeatures(final Feature... aFeatureArray) {
        return setExtraFeatures(Arrays.asList(aFeatureArray));
    }

    /**
     * Sets the largest area, in pixels, that the image service returns. An area of 0 removes it.
     *
     * @param aMaxArea A largest area
     * @return This image service
     * @throws IllegalArgumentException If the area is negative
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setMaxArea(final long aMaxArea) {
        if (aMaxArea < 0) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_207, ImageAPI.MAX_AREA, aMaxArea));
        }

        myMaxArea = aMaxArea;
        return (T) this;
    }

    /**
     * Sets the largest height that the image service returns. A height of 0 removes it.
     *
     * @param aMaxHeight A largest height
     * @return This image service
     * @throws IllegalArgumentException If the height is negative
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setMaxHeight(final int aMaxHeight) {
        myMaxHeight = checkDimension(ImageAPI.MAX_HEIGHT, aMaxHeight);
        return (T) this;
    }

    /**
     * Sets the largest width that the image service returns. A width of 0 removes it.
     *
     * @param aMaxWidth A largest width
     * @return This image service
     * @throws IllegalArgumentException If the width is negative
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setMaxWidth(final int aMaxWidth) {
        myMaxWidth = checkDimension(ImageAPI.MAX_WIDTH, aMaxWidth);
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
        aService.myMaxWidth = myMaxWidth;
        aService.myMaxHeight = myMaxHeight;
        aService.myMaxArea = myMaxArea;

        if (myFeatures != null) {
            aService.myFeatures = new ArrayList<>(myFeatures); // Features are immutable
        }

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
