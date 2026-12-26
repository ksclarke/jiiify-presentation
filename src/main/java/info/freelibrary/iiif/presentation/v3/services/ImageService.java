
package info.freelibrary.iiif.presentation.v3.services;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.image.Feature;
import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;

/**
 * An interface for image service implementations.
 */
public sealed interface ImageService extends Service permits ImageService2, ImageService3 {

    /**
     * Gets the image service's extra formats.
     *
     * @return The list of extra formats
     */
    List<Format> getExtraFormats();

    /**
     * Gets the image service's extra features: those it supports beyond its compliance level.
     *
     * @return The list of extra features
     */
    List<Feature> getExtraFeatures();

    /**
     * Gets the largest area, in pixels, that the image service returns, if it has one.
     *
     * @return The largest area, or an empty optional if it hasn't been set
     */
    OptionalLong getMaxArea();

    /**
     * Gets the largest height that the image service returns, if it has one.
     *
     * @return The largest height, or an empty optional if it hasn't been set
     */
    OptionalInt getMaxHeight();

    /**
     * Gets the largest width that the image service returns, if it has one.
     *
     * @return The largest width, or an empty optional if it hasn't been set
     */
    OptionalInt getMaxWidth();

    /**
     * Gets the image service's extra qualities.
     *
     * @return The list of extra qualities
     */
    List<Quality> getExtraQualities();

    /**
     * Gets the image service's height, if it has one.
     *
     * @return The height for the image service, or an empty optional if it hasn't been set
     */
    OptionalInt getHeight();

    /**
     * Gets the protocol for an Image API service.
     *
     * @return The image service protocol
     */
    Optional<String> getProtocol();

    /**
     * Gets the service's sizes.
     *
     * @return A list of sizes supported by the service
     */
    List<Size> getSizes();

    /**
     * Gets the service's tiles.
     *
     * @return A list of tiles supported by the service
     */
    List<Tile> getTiles();

    /**
     * Gets the image service's width, if it has one.
     *
     * @return The width for the image service, or an empty optional if it hasn't been set
     */
    OptionalInt getWidth();

    /**
     * Sets the image service's extra formats.
     *
     * @param aFormatArray A list of extra formats
     * @return This image service
     */
    ImageService setExtraFormats(Format... aFormatArray);

    /**
     * Sets the image service's extra formats.
     *
     * @param aFormatList A list of extra formats
     * @return This image service
     */
    ImageService setExtraFormats(List<Format> aFormatList);

    /**
     * Sets the image service's extra qualities.
     *
     * @param aQualityList A list of extra qualities
     * @return This image service
     */
    ImageService setExtraQualities(List<Quality> aQualityList);

    /**
     * Sets the image service's extra qualities.
     *
     * @param aQualityArray An array of extra qualities
     * @return This image service
     */
    ImageService setExtraQualities(Quality... aQualityArray);

    /**
     * Sets the image service's extra features, replacing any it already has.
     *
     * @param aFeatureList A list of extra features
     * @return This image service
     */
    ImageService setExtraFeatures(List<Feature> aFeatureList);

    /**
     * Sets the image service's extra features, replacing any it already has.
     *
     * @param aFeatureArray An array of extra features
     * @return This image service
     */
    ImageService setExtraFeatures(Feature... aFeatureArray);

    /**
     * Sets the largest area, in pixels, that the image service returns. An area of 0 removes it.
     *
     * @param aMaxArea A largest area
     * @return This image service
     * @throws IllegalArgumentException If the area is negative
     */
    ImageService setMaxArea(long aMaxArea);

    /**
     * Sets the largest height that the image service returns. A height of 0 removes it.
     *
     * @param aMaxHeight A largest height
     * @return This image service
     * @throws IllegalArgumentException If the height is negative
     */
    ImageService setMaxHeight(int aMaxHeight);

    /**
     * Sets the largest width that the image service returns. A width of 0 removes it.
     *
     * @param aMaxWidth A largest width
     * @return This image service
     * @throws IllegalArgumentException If the width is negative
     */
    ImageService setMaxWidth(int aMaxWidth);

    /**
     * Sets the image service's height. A height of 0 removes it.
     *
     * @param aHeight A height of an image service image
     * @return The image service
     * @throws IllegalArgumentException If the height is negative
     */
    ImageService setHeight(int aHeight);

    /**
     * Sets whether the protocol should be included in the output JSON.
     *
     * @param aSetValue Whether the protocol should be serialized
     * @return The image service
     */
    ImageService setProtocol(boolean aSetValue);

    /**
     * Sets the service's sizes from a list of sizes.
     *
     * @param aSizeList A list of sizes for the service
     * @return This image service
     */
    ImageService setSizes(List<Size> aSizeList);

    /**
     * Sets the service's sizes from an array of sizes.
     *
     * @param aSizeArray An array of sizes for the service
     * @return This image service
     */
    ImageService setSizes(Size... aSizeArray);

    /**
     * Sets the service's tiles from a list of tiles.
     *
     * @param aTileList A list of tiles for the service
     * @return This image service
     */
    ImageService setTiles(List<Tile> aTileList);

    /**
     * Sets the service's tiles from an array of tiles.
     *
     * @param aTileArray An array of tiles for the service
     * @return This image service
     */
    ImageService setTiles(Tile... aTileArray);

    /**
     * Sets the image service's width. A width of 0 removes it.
     *
     * @param aWidth A width of an image service image
     * @return The image service
     * @throws IllegalArgumentException If the width is negative
     */
    ImageService setWidth(int aWidth);

    /**
     * An {@code ImageService} profile.
     */
    sealed interface Profile extends Service.Profile permits ImageService2.Profile, ImageService3.Profile {

        /**
         * Gets an {@code ImageService} profile from the supplied profile label.
         *
         * @param aLabel A profile label
         * @return An {@code ImageService.Profile} optional if found; or, an empty optional if not
         */
        static Optional<Profile> fromLabel(final String aLabel) {
            final Optional<ImageService3.Profile> profile = ImageService3.Profile.fromLabel(aLabel);

            if (profile.isPresent()) {
                return profile.map(ImageService.Profile.class::cast);
            }

            return ImageService2.Profile.fromLabel(aLabel).map(ImageService.Profile.class::cast);
        }
    }

}
