package info.freelibrary.iiif.presentation.v3.services.image;

import java.util.Optional;

import info.freelibrary.util.Labeled;

/**
 * The features an image service can support, beyond those of its compliance level. Image API 3 lists them as
 * {@code extraFeatures}, and Image API 2 as {@code supports} in its profile object. The four features marked as Image
 * API 2 only aren't part of Image API 3.
 */
public enum Feature implements Labeled {

    /** Redirects the base URI to the image information document. */
    BASE_URI_REDIRECT("baseUriRedirect"),

    /** Includes a canonical link header in responses. */
    CANONICAL_LINK_HEADER("canonicalLinkHeader"),

    /** Supports cross-origin resource sharing. */
    CORS("cors"),

    /** Returns the JSON-LD media type when requested. */
    JSONLD_MEDIA_TYPE("jsonldMediaType"),

    /** Mirrors the image before rotating it. */
    MIRRORING("mirroring"),

    /** Includes a profile link header in responses. */
    PROFILE_LINK_HEADER("profileLinkHeader"),

    /** Selects a region by percentages. */
    REGION_BY_PCT("regionByPct"),

    /** Selects a region by pixels. */
    REGION_BY_PX("regionByPx"),

    /** Selects a square region. */
    REGION_SQUARE("regionSquare"),

    /** Rotates by any angle. */
    ROTATION_ARBITRARY("rotationArbitrary"),

    /** Rotates by multiples of 90 degrees. */
    ROTATION_BY_90S("rotationBy90s"),

    /** Image API 2 only: sizes above the full size. */
    SIZE_ABOVE_FULL("sizeAboveFull"),

    /** Sizes within a width and height, keeping the aspect ratio. */
    SIZE_BY_CONFINED_WH("sizeByConfinedWh"),

    /** Image API 2 only: sizes to a width and height, changing the aspect ratio. */
    SIZE_BY_DISTORTED_WH("sizeByDistortedWh"),

    /** Image API 2 only: sizes to exactly a width and height. */
    SIZE_BY_FORCED_WH("sizeByForcedWh"),

    /** Sizes by height. */
    SIZE_BY_H("sizeByH"),

    /** Sizes by percentage. */
    SIZE_BY_PCT("sizeByPct"),

    /** Sizes by width. */
    SIZE_BY_W("sizeByW"),

    /** Sizes by width and height. */
    SIZE_BY_WH("sizeByWh"),

    /** Image API 2 only: sizes listed in the image information. */
    SIZE_BY_WH_LISTED("sizeByWhListed"),

    /** Sizes above the full size. */
    SIZE_UPSCALING("sizeUpscaling");

    /** The feature's label. */
    private final String myLabel;

    /**
     * Creates a feature from its label.
     *
     * @param aLabel The feature's label
     */
    Feature(final String aLabel) {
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
     * Gets a feature from its label, ignoring case.
     *
     * @param aLabel A feature label
     * @return The feature, or an empty optional if the label isn't a known feature's
     */
    public static Optional<Feature> fromLabel(final String aLabel) {
        for (final Feature feature : values()) {
            if (feature.label().equalsIgnoreCase(aLabel)) {
                return Optional.of(feature);
            }
        }

        return Optional.empty();
    }
}
