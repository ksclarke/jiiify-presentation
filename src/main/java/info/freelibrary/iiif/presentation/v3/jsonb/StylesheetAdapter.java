package info.freelibrary.iiif.presentation.v3.jsonb;

import java.net.URI;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation.Stylesheet;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import info.freelibrary.util.StringUtils;

/**
 * A JSONB adapter for painting annotation stylesheets, which are either a URI string or an object with inline CSS.
 */
public final class StylesheetAdapter implements JsonAdapter<Stylesheet> {

    /** The message for a stylesheet with neither a URI nor a CSS value. */
    private static final String MISSING_VALUE = "A stylesheet requires a URI or CSS value";

    @Override
    public Stylesheet fromJson(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        if (aReader.currentToken() == Token.STRING) {
            final String uri = aReader.readString();

            if (StringUtils.trimToNull(uri) == null) {
                throw new IllegalArgumentException(MISSING_VALUE);
            }

            return new Stylesheet(URI.create(uri));
        }

        final String value = readValue(aReader);

        if (StringUtils.trimToNull(value) == null) {
            throw new IllegalArgumentException(MISSING_VALUE);
        }

        return new Stylesheet(value);
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Stylesheet aStylesheet) {
        if (aStylesheet == null) {
            aWriter.nullValue();
        } else if (aStylesheet.getURI().isPresent()) {
            aWriter.value(aStylesheet.getURI().get().toString());
        } else if (aStylesheet.getValue().isPresent()) {
            aWriter.beginObject();
            aWriter.name(JsonKeys.TYPE);
            aWriter.value(Stylesheet.TYPE);
            aWriter.name(JsonKeys.VALUE);
            aWriter.value(aStylesheet.getValue().get());
            aWriter.endObject();
        }
    }

    /**
     * Builds a stylesheet from its tree, which is either a URI string or an object with inline CSS.
     *
     * @param aNode The stylesheet tree
     * @return The stylesheet
     * @throws IllegalArgumentException If the stylesheet has neither a URI nor a CSS value
     */
    static Stylesheet fromTree(final JsonNode aNode) {
        final String value = aNode.isTextual() ? aNode.asText() : textOf(aNode.get(JsonKeys.VALUE));

        if (StringUtils.trimToNull(value) == null) {
            throw new IllegalArgumentException(MISSING_VALUE);
        }

        return aNode.isTextual() ? new Stylesheet(URI.create(value)) : new Stylesheet(value);
    }

    /**
     * Gets the text of a value node.
     *
     * @param aNode A node, which may be {@code null}
     * @return The text, or {@code null} if the node is missing or null
     */
    private static String textOf(final JsonNode aNode) {
        return aNode == null || aNode.isNull() ? null : aNode.asText();
    }

    /**
     * Reads the value field of an inline stylesheet object, skipping its other fields.
     *
     * @param aReader The JSON reader, positioned at the stylesheet object
     * @return The CSS value, or {@code null} if there isn't one
     */
    private static String readValue(final JsonReader aReader) {
        String value = null;

        aReader.beginObject();

        while (aReader.hasNextField()) {
            if (JsonKeys.VALUE.equals(aReader.nextField()) && !aReader.isNullValue()) {
                value = aReader.readString();
            } else {
                aReader.skipValue();
            }
        }

        aReader.endObject();

        return value;
    }
}
