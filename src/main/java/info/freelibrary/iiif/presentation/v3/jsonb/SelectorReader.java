package info.freelibrary.iiif.presentation.v3.jsonb;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.properties.selectors.ImageApiSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.PointSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.SvgSelector;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import org.jsoup.Jsoup;
import org.jsoup.parser.Parser;

/**
 * Builds the selector classes from their JSON fields, using the same rules as the Jackson selector deserializer.
 */
final class SelectorReader {

    /** The default value for a missing point coordinate. */
    private static final int MISSING = -1;

    /** The default value for a missing point time. */
    private static final float MISSING_TIME = -1F;

    /**
     * Prevents instantiation of this reader.
     */
    private SelectorReader() {
        // This intentionally left empty
    }

    /**
     * Reads a fragment selector. A missing conformsTo is allowed, but any other value must be the media fragment URI.
     *
     * @param aNodes The selector's property nodes, keyed by JSON field name
     * @return A media fragment selector
     * @throws IllegalArgumentException If conformsTo isn't the media fragment specification
     */
    static MediaFragmentSelector readFragment(final Map<String, JsonNode> aNodes) {
        final JsonNode conformsTo = aNodes.get(JsonKeys.CONFORMS_TO);
        final String value = aNodes.get(JsonKeys.VALUE).asText();

        if (conformsTo == null) {
            return new MediaFragmentSelector(value);
        }

        try {
            final URI uri = new URI(conformsTo.asText());

            if (MediaFragmentSelector.MEDIA_FRAGMENT_SPECIFICATION_URI.equals(uri)) {
                return new MediaFragmentSelector(value);
            }
        } catch (final URISyntaxException details) {
            throw new IllegalArgumentException(details.getMessage(), details);
        }

        throw new IllegalArgumentException("Unsupported fragment selector conformsTo: " + conformsTo.asText());
    }

    /**
     * Reads an image API selector from its optional text fields.
     *
     * @param aNodes The selector's property nodes, keyed by JSON field name
     * @return An image API selector
     */
    static ImageApiSelector readImageApi(final Map<String, JsonNode> aNodes) {
        final ImageApiSelector selector = new ImageApiSelector();

        text(aNodes, ImageApiSelector.SIZE).ifPresent(selector::setSize);
        text(aNodes, ImageApiSelector.REGION).ifPresent(selector::setRegion);
        text(aNodes, ImageApiSelector.FORMAT).ifPresent(selector::setFormat);
        text(aNodes, ImageApiSelector.QUALITY).ifPresent(selector::setQuality);
        text(aNodes, ImageApiSelector.ROTATION).ifPresent(selector::setRotation);

        return selector;
    }

    /**
     * Reads a point selector, which needs a time or both an X and a Y coordinate.
     *
     * @param aNodes The selector's property nodes, keyed by JSON field name
     * @return A point selector
     * @throws IllegalArgumentException If the point has neither a time nor both coordinates
     */
    static PointSelector readPoint(final Map<String, JsonNode> aNodes) {
        final int pointX = integer(aNodes, PointSelector.X_COORDINATE);
        final int pointY = integer(aNodes, PointSelector.Y_COORDINATE);
        final float pointT = time(aNodes, PointSelector.T_COORDINATE);
        final boolean hasXY = pointX != MISSING && pointY != MISSING;

        if (pointT == MISSING_TIME && !hasXY) {
            throw new IllegalArgumentException("A point selector requires a time or both X and Y coordinates");
        }

        if (pointT != MISSING_TIME) {
            return hasXY ? new PointSelector(pointX, pointY, pointT) : new PointSelector(pointT);
        }

        return new PointSelector(pointX, pointY);
    }

    /**
     * Reads an SVG selector from its value, which is parsed as XML.
     *
     * @param aNodes The selector's property nodes, keyed by JSON field name
     * @return An SVG selector, or {@code null} if there's no value
     */
    static SvgSelector readSvg(final Map<String, JsonNode> aNodes) {
        final Optional<String> value = text(aNodes, JsonKeys.VALUE);

        return value.map(svg -> new SvgSelector(Jsoup.parse(svg, "", Parser.xmlParser()))).orElse(null);
    }

    /**
     * Gets the text of an optional field.
     *
     * @param aNodes The property nodes, keyed by JSON field name
     * @param aName The field name
     * @return The text, if the field is present
     */
    private static Optional<String> text(final Map<String, JsonNode> aNodes, final String aName) {
        final JsonNode node = aNodes.get(aName);

        return node == null ? Optional.empty() : Optional.ofNullable(node.asText());
    }

    /**
     * Gets an integer coordinate, or the missing marker when it's absent.
     *
     * @param aNodes The property nodes, keyed by JSON field name
     * @param aName The field name
     * @return The coordinate, or {@link #MISSING}
     */
    private static int integer(final Map<String, JsonNode> aNodes, final String aName) {
        final JsonNode node = aNodes.get(aName);

        return node == null ? MISSING : node.asInt(MISSING);
    }

    /**
     * Gets a time value, or the missing marker when it's absent.
     *
     * @param aNodes The property nodes, keyed by JSON field name
     * @param aName The field name
     * @return The time, or {@link #MISSING_TIME}
     */
    private static float time(final Map<String, JsonNode> aNodes, final String aName) {
        final JsonNode node = aNodes.get(aName);

        return node == null ? MISSING_TIME : node.floatValue();
    }
}
