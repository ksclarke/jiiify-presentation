
package info.freelibrary.iiif.presentation.v3.services;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import info.freelibrary.iiif.presentation.v3.services.image.Format;

/**
 * A service that will return information about a particular image via <a href="https://iiif.io/api/image/3/">IIIF Image
 * API 3</a>.
 */
public final class ImageService3 extends AbstractImageService<ImageService3> implements ImageService {

    /** The default profile level for the image info service. */
    private static final ImageService3.Profile DEFAULT_LEVEL = ImageService3.Profile.LEVEL_TWO;

    /** The formats the service prefers, most preferred first. */
    private List<Format> myPreferredFormats;

    /**
     * Creates a new IIIF Image API 3 service.
     *
     * @param aID The ID
     */
    public ImageService3(final String aID) {
        super(aID, ImageService3.class.getSimpleName(), DEFAULT_LEVEL);
    }

    /**
     * Creates a new IIIF Image API 3 service.
     *
     * @param aProfile A profile for the service
     * @param aID The ID
     */
    public ImageService3(final String aID, final ImageService3.Profile aProfile) {
        super(aID, ImageService3.class.getSimpleName(), aProfile);
    }

    /**
     * Creates a new IIIF Image API 3 service from an existing one.
     *
     * @param aService An image service to copy
     */
    public ImageService3(final ImageService3 aService) {
        super(aService.getID().orElseThrow(), ImageService3.class.getSimpleName(),
                (ImageService.Profile) aService.getProfile().orElseThrow());
        aService.copyTo(this);

        if (aService.myPreferredFormats != null) {
            myPreferredFormats = new ArrayList<>(aService.myPreferredFormats); // Formats are immutable
        }
    }

    /**
     * Creates a copy of this service.
     *
     * @return A copy of this service
     */
    @Override
    public ImageService3 copy() {
        return new ImageService3(this);
    }

    /**
     * Gets the formats the service prefers, most preferred first. Only Image API 3 has preferred formats.
     *
     * @return The service's preferred formats
     */
    public List<Format> getPreferredFormats() {
        if (myPreferredFormats == null) {
            myPreferredFormats = new ArrayList<>();
        }

        return myPreferredFormats;
    }

    /**
     * Sets the formats the service prefers, most preferred first, replacing any it already has.
     *
     * @param aFormatList A list of preferred formats
     * @return This service
     */
    public ImageService3 setPreferredFormats(final List<Format> aFormatList) {
        myPreferredFormats = new ArrayList<>(aFormatList);
        return this;
    }

    /**
     * Sets the formats the service prefers, most preferred first, replacing any it already has.
     *
     * @param aFormatArray An array of preferred formats
     * @return This service
     */
    public ImageService3 setPreferredFormats(final Format... aFormatArray) {
        return setPreferredFormats(Arrays.asList(aFormatArray));
    }

    /**
     * The profiles (API compliance levels) supported by an {@link ImageService3}.
     */
    public enum Profile implements ImageService.Profile {

        /**
         * The level1 profile (Cf. http://iiif.io/api/image/3/level1.json)
         */
        LEVEL_ONE("level1"),

        /**
         * The level2 profile (Cf. http://iiif.io/api/image/3/level2.json)
         */
        LEVEL_TWO("level2"),

        /**
         * The level0 profile (Cf. http://iiif.io/api/image/3/level0.json)
         */
        LEVEL_ZERO("level0");

        /**
         * An image service profile label.
         */
        private final String myLabel;

        /**
         * Creates a new profile from the supplied profile label.
         *
         * @param aLabel An image service profile label
         */
        Profile(final String aLabel) {
            myLabel = aLabel;
        }

        /**
         * Creates an image service profile from the supplied label.
         *
         * @param aLabel A profile label
         * @return An image service profile
         */
        public static Optional<ImageService3.Profile> fromLabel(final String aLabel) {
            return Profiles.fromLabel(ImageService3.Profile.class, aLabel);
        }

        @Override
        public String label() {
            return myLabel;
        }

        @Override
        public String toString() {
            return myLabel;
        }
    }

}
