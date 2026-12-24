
package info.freelibrary.iiif.presentation.v3.services;

import java.util.Optional;

/**
 * A service that will return information about a particular image via <a href="https://iiif.io/api/image/2/">IIIF Image
 * API 2</a>.
 */
public final class ImageService2 extends AbstractImageService<ImageService2> implements ImageService {

    /** The default profile level for the image info service. */
    private static final ImageService2.Profile DEFAULT_LEVEL = ImageService2.Profile.LEVEL_TWO;

    /**
     * Creates a new IIIF Image API 2 service with a default level of two.
     *
     * @param aID The ID
     */
    public ImageService2(final String aID) {
        super(aID, ImageService2.class.getSimpleName(), DEFAULT_LEVEL);
    }

    /**
     * Creates a new IIIF Image API 2 service.
     *
     * @param aProfile A profile for the service
     * @param aID The ID
     */
    public ImageService2(final String aID, final ImageService2.Profile aProfile) {
        super(aID, ImageService2.class.getSimpleName(), aProfile);
    }

    /**
     * Creates a new IIIF Image API 2 service from an existing one.
     *
     * @param aService An image service to copy
     */
    public ImageService2(final ImageService2 aService) {
        super(aService.getID().orElseThrow(), ImageService2.class.getSimpleName(),
                (ImageService.Profile) aService.getProfile().orElseThrow());
        aService.copyTo(this);
    }

    /**
     * Creates a copy of this service.
     *
     * @return A copy of this service
     */
    @Override
    public ImageService2 copy() {
        return new ImageService2(this);
    }

    /**
     * The profiles (API compliance levels) supported by an {@link ImageService2}.
     */
    public enum Profile implements ImageService.Profile {

        /** The <a href="http://iiif.io/api/image/2/level1.json">Level One</a> definition. */
        LEVEL_ONE("http://iiif.io/api/image/2/level1.json"),

        /** The <a href="http://iiif.io/api/image/2/level2.json">Level Two</a> definition. */
        LEVEL_TWO("http://iiif.io/api/image/2/level2.json"),

        /** The <a href="http://iiif.io/api/image/2/level0.json">Level Zero</a> definition. */
        LEVEL_ZERO("http://iiif.io/api/image/2/level0.json");

        /** The image service profile label. */
        private final String myLabel;

        /**
         * Creates a new image service profile from the supplied label.
         *
         * @param aLabel An image service profile label
         */
        Profile(final String aLabel) {
            myLabel = aLabel;
        }

        @Override
        public String label() {
            return myLabel;
        }

        @Override
        public String toString() {
            return myLabel;
        }

        /**
         * Creates an image service profile from the supplied label.
         *
         * @param aLabel A profile label
         * @return An image service profile
         */
        public static Optional<ImageService2.Profile> fromLabel(final String aLabel) {
            return Profiles.fromLabel(ImageService2.Profile.class, aLabel);
        }
    }

}
