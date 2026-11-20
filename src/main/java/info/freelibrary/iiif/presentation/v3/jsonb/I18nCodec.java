package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.properties.I18n;

/**
 * Reads and writes internationalized values, which are objects that map language tags to arrays of strings.
 */
final class I18nCodec {

    /**
     * Prevents instantiation of this codec.
     */
    private I18nCodec() {
        // This intentionally left empty
    }

    /**
     * Reads an internationalized value from the reader's current object. Languages whose value isn't an array are
     * skipped, as Jackson skips them.
     *
     * @param aReader The JSON reader positioned at the start of the object
     * @return The internationalizations in the order they appear
     */
    static List<I18n> read(final JsonReader aReader) {
        final List<I18n> i18ns = new ArrayList<>();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            final String langTag = aReader.nextField();

            if (aReader.currentToken() == JsonReader.Token.BEGIN_ARRAY) {
                i18ns.add(new I18n(langTag, readStrings(aReader)));
            } else {
                aReader.skipValue();
            }
        }

        aReader.endObject();

        return i18ns;
    }

    /**
     * Builds the internationalizations from a Jackson tree, skipping languages whose value isn't an array.
     *
     * @param aNode A JSON object that maps language tags to arrays of strings
     * @return The internationalizations in the order they appear
     */
    static List<I18n> fromTree(final JsonNode aNode) {
        final List<I18n> i18ns = new ArrayList<>();
        final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

        while (fields.hasNext()) {
            final Map.Entry<String, JsonNode> field = fields.next();

            if (field.getValue().isArray()) {
                final List<String> values = new ArrayList<>();

                field.getValue().forEach(value -> values.add(value.asText()));
                i18ns.add(new I18n(field.getKey(), values));
            }
        }

        return i18ns;
    }

    /**
     * Writes internationalizations as an object that maps each language tag to its values. An empty list is written as
     * {@code null}, as Jackson does.
     *
     * @param aWriter The JSON writer
     * @param aI18ns The internationalizations
     */
    static void write(final JsonWriter aWriter, final List<I18n> aI18ns) {
        if (aI18ns.isEmpty()) {
            aWriter.nullValue();
        } else {
            writeObject(aWriter, aI18ns);
        }
    }

    /**
     * Writes internationalizations as an object that maps each language tag to its values, including when the list is
     * empty.
     *
     * @param aWriter The JSON writer
     * @param aI18ns The internationalizations
     */
    static void writeObject(final JsonWriter aWriter, final List<I18n> aI18ns) {
        aWriter.beginObject();

        for (final I18n i18n : aI18ns) {
            aWriter.name(i18n.getLang());
            aWriter.beginArray();

            for (final String value : i18n.getValues()) {
                aWriter.value(value);
            }

            aWriter.endArray();
        }

        aWriter.endObject();
    }

    /**
     * Reads the string values of a language's array.
     *
     * @param aReader The JSON reader positioned at the start of the array
     * @return The strings in the array
     */
    private static List<String> readStrings(final JsonReader aReader) {
        final List<String> values = new ArrayList<>();

        aReader.beginArray();

        while (aReader.hasNextElement()) {
            values.add(JacksonBridgeAdapter.readTree(aReader).asText());
        }

        aReader.endArray();

        return values;
    }
}
