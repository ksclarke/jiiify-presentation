package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.properties.selectors.AudioContentSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.FragmentSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.ImageApiSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.PointSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.SvgSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.VisualContentSelector;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import org.jsoup.nodes.Document.OutputSettings;

/**
 * A JSONB adapter for selectors. Chooses the selector class from its type, as the Jackson selector deserializer does.
 */
public final class SelectorAdapter implements JsonAdapter<Selector> {

    /** The type of an audio content selector. */
    private static final String AUDIO = "AudioContentSelector";

    /** The type of a visual content selector. */
    private static final String VISUAL = "VisualContentSelector";

    /** The type of a fragment selector. */
    private static final String FRAGMENT = "FragmentSelector";

    /** The type of an image API selector. */
    private static final String IMAGE_API = "ImageApiSelector";

    /** The type of a point selector. */
    private static final String POINT = "PointSelector";

    /** The type of an SVG selector. */
    private static final String SVG = "SvgSelector";

    /** The character that's replaced in SVG output, because the SVG sits inside a JSON string. */
    private static final char DOUBLE_QUOTE = '"';

    /** The replacement for a double quote in SVG output. */
    private static final char SINGLE_QUOTE = '\'';

    @Override
    public Selector fromJson(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        final Map<String, JsonNode> nodes = readNodes(aReader);
        final JsonNode type = nodes.get(JsonKeys.TYPE);

        if (type == null) {
            return null;
        }

        return switch (type.asText()) {
            case AUDIO -> new AudioContentSelector();
            case VISUAL -> new VisualContentSelector();
            case FRAGMENT -> SelectorReader.readFragment(nodes);
            case IMAGE_API -> SelectorReader.readImageApi(nodes);
            case POINT -> SelectorReader.readPoint(nodes);
            case SVG -> SelectorReader.readSvg(nodes);
            default -> null;
        };
    }

    /**
     * Reads a selector object's non-null fields into a map, keyed by field name.
     *
     * @param aReader The JSON reader, positioned at the selector object
     * @return The field nodes
     */
    private static Map<String, JsonNode> readNodes(final JsonReader aReader) {
        final Map<String, JsonNode> nodes = new HashMap<>();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            final String name = aReader.nextField();
            final JsonNode node = JacksonBridgeAdapter.readTree(aReader);

            if (!node.isNull()) {
                nodes.put(name, node);
            }
        }

        aReader.endObject();

        return nodes;
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Selector aSelector) {
        if (aSelector == null) {
            aWriter.nullValue();
            return;
        }

        aWriter.beginObject();
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aSelector.getType());

        if (aSelector instanceof FragmentSelector fragment) {
            writeFragment(aWriter, fragment);
        } else if (aSelector instanceof ImageApiSelector imageApi) {
            writeImageApi(aWriter, imageApi);
        } else if (aSelector instanceof PointSelector point) {
            writePoint(aWriter, point);
        } else if (aSelector instanceof SvgSelector svg) {
            writeSvg(aWriter, svg);
        }

        aWriter.endObject();
    }

    /**
     * Writes a fragment selector's conformsTo and value.
     *
     * @param aWriter The JSON writer
     * @param aFragment The fragment selector
     */
    private static void writeFragment(final JsonWriter aWriter, final FragmentSelector aFragment) {
        aWriter.name(JsonKeys.CONFORMS_TO);
        aWriter.value(aFragment.getConformsTo().toString());
        aWriter.name(JsonKeys.VALUE);
        aWriter.value(aFragment.toString());
    }

    /**
     * Writes the image API selector's fields that are present.
     *
     * @param aWriter The JSON writer
     * @param aImageApi The image API selector
     */
    private static void writeImageApi(final JsonWriter aWriter, final ImageApiSelector aImageApi) {
        writeOptional(aWriter, ImageApiSelector.REGION, aImageApi.getRegion());
        writeOptional(aWriter, ImageApiSelector.SIZE, aImageApi.getSize());
        writeOptional(aWriter, ImageApiSelector.ROTATION, aImageApi.getRotation());
        writeOptional(aWriter, ImageApiSelector.QUALITY, aImageApi.getQuality());
        writeOptional(aWriter, ImageApiSelector.FORMAT, aImageApi.getFormat());
    }

    /**
     * Writes the point selector's time and coordinates that are present.
     *
     * @param aWriter The JSON writer
     * @param aPoint The point selector
     */
    private static void writePoint(final JsonWriter aWriter, final PointSelector aPoint) {
        final Optional<Float> seconds = aPoint.getSeconds() == null ? Optional.empty() : aPoint.getSeconds();
        final OptionalInt x = aPoint.getX() == null ? OptionalInt.empty() : aPoint.getX();
        final OptionalInt y = aPoint.getY() == null ? OptionalInt.empty() : aPoint.getY();

        if (seconds.isPresent()) {
            aWriter.name(PointSelector.T_COORDINATE);
            aWriter.value(seconds.get().doubleValue());
        }

        if (x.isPresent()) {
            aWriter.name(PointSelector.X_COORDINATE);
            aWriter.value(x.getAsInt());
        }

        if (y.isPresent()) {
            aWriter.name(PointSelector.Y_COORDINATE);
            aWriter.value(y.getAsInt());
        }
    }

    /**
     * Writes an SVG selector's value as XML, without pretty printing, and with single quotes in place of double quotes.
     *
     * @param aWriter The JSON writer
     * @param aSvg The SVG selector
     */
    private static void writeSvg(final JsonWriter aWriter, final SvgSelector aSvg) {
        final OutputSettings output = aSvg.getValue().outputSettings();

        output.prettyPrint(false).syntax(OutputSettings.Syntax.xml);

        aWriter.name(JsonKeys.VALUE);
        aWriter.value(aSvg.getValue().outerHtml().replace(DOUBLE_QUOTE, SINGLE_QUOTE));
    }

    /**
     * Writes a string field when its value is present.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The optional value
     */
    private static void writeOptional(final JsonWriter aWriter, final String aName, final Optional<String> aValue) {
        if (aValue.isPresent()) {
            aWriter.name(aName);
            aWriter.value(aValue.get());
        }
    }
}
