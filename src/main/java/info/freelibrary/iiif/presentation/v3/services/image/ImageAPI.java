
package info.freelibrary.iiif.presentation.v3.services.image;

/**
 * Constants related to the <a href="https://iiif.io/api/image/">IIIF Image API</a>.
 */
public final class ImageAPI {

    /** The default protocol for the image API. */
    public static final String DEFAULT_PROTOCOL = "http://iiif.io/api/image";

    /** The image API's extra formats. */
    public static final String EXTRA_FORMATS = "extraFormats";

    /** The image API's extra qualities. */
    public static final String EXTRA_QUALITIES = "extraQualities";

    /** The extra formats in an Image API 2 profile object, which version 3 calls extra formats. */
    public static final String FORMATS = "formats";

    /** The extra qualities in an Image API 2 profile object, which version 3 calls extra qualities. */
    public static final String QUALITIES = "qualities";

    /** The key for an Image API 2 profile object's supported features. */
    public static final String SUPPORTS = "supports";

    /** The key for an image service's extra features (Image API 3). */
    public static final String EXTRA_FEATURES = "extraFeatures";

    /** The key for the largest area an image service returns. */
    public static final String MAX_AREA = "maxArea";

    /** The key for the largest height an image service returns. */
    public static final String MAX_HEIGHT = "maxHeight";

    /** The key for the largest width an image service returns. */
    public static final String MAX_WIDTH = "maxWidth";

    /** The key for an image service's preferred formats (Image API 3). */
    public static final String PREFERRED_FORMATS = "preferredFormats";

    /** The image API's protocol. */
    public static final String PROTOCOL = "protocol";

    /** The image API's scale factors. */
    public static final String SCALE_FACTORS = "scaleFactors";

    /** The image API's sizes. */
    public static final String SIZES = "sizes";

    /** The image API's tiles. */
    public static final String TILES = "tiles";

    /**
     * Creates a new ImageAPI constants class.
     */
    private ImageAPI() {
        // This is intentionally left empty.
    }
}
