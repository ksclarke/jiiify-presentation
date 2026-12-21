package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.Iterator;
import java.util.Map;

import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * Streams avaje JSON tokens into a {@link JsonTree}, and writes a tree back out with the typed avaje writer methods.
 * Unlike {@code rawValue}, the typed methods keep non-ASCII text intact.
 */
final class JsonTrees {

    /** Prevents instantiation of this utility class. */
    private JsonTrees() {
    }

    /**
     * Parses a JSON value from text.
     *
     * @param aJson A JSON value
     * @return The tree for the value
     */
    static JsonTree parse(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        try (JsonReader reader = jsonb.reader(aJson)) {
            return read(reader);
        }
    }

    /**
     * Binds a tree that has already been built with a registered adapter, without writing it out as text first.
     *
     * @param <T> The type to bind to
     * @param aJsonb The avaje configuration whose adapter is used
     * @param aClass The class to bind to
     * @param aNode A tree
     * @return The bound value
     */
    static <T> T bind(final Jsonb aJsonb, final Class<T> aClass, final JsonTree aNode) {
        try (TreeReader reader = new TreeReader(aNode)) {
            return aJsonb.adapter(aClass).fromJson(reader);
        }
    }

    /**
     * Streams the reader's current value into a tree. When the reader already walks a tree, its current subtree is
     * returned as it is.
     *
     * @param aReader An avaje JSON reader
     * @return The tree for the current value
     */
    static JsonTree read(final JsonReader aReader) {
        if (aReader instanceof final TreeReader treeReader) {
            return treeReader.takeTree();
        }

        final Token token = aReader.currentToken();

        return switch (token) {
            case BEGIN_OBJECT -> readObject(aReader);
            case BEGIN_ARRAY -> readArray(aReader);
            case STRING -> JsonTree.text(aReader.readString());
            case NUMBER -> JsonTree.number(aReader.readDecimal());
            case BOOLEAN -> JsonTree.bool(aReader.readBoolean());
            case NULL -> {
                aReader.skipValue();
                yield JsonTree.nullNode();
            }
        };
    }

    /**
     * Streams an object into a tree.
     *
     * @param aReader An avaje JSON reader positioned at an object
     * @return The object's tree
     */
    private static JsonTree readObject(final JsonReader aReader) {
        final JsonTree object = JsonTree.object();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            final String field = aReader.nextField();

            object.set(field, read(aReader));
        }

        aReader.endObject();

        return object;
    }

    /**
     * Streams an array into a tree.
     *
     * @param aReader An avaje JSON reader positioned at an array
     * @return The array's tree
     */
    private static JsonTree readArray(final JsonReader aReader) {
        final JsonTree array = JsonTree.array();

        aReader.beginArray();

        while (aReader.hasNextElement()) {
            array.add(read(aReader));
        }

        aReader.endArray();

        return array;
    }

    /**
     * Writes a tree with the typed avaje writer methods. Null values are written even when the configuration omits
     * nulls, so a tree is written exactly as it was read.
     *
     * @param aWriter An avaje JSON writer
     * @param aNode A tree
     */
    static void write(final JsonWriter aWriter, final JsonTree aNode) {
        if (aNode.isObject()) {
            aWriter.beginObject();

            final Iterator<Map.Entry<String, JsonTree>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonTree> field = fields.next();

                aWriter.name(field.getKey());
                write(aWriter, field.getValue());
            }

            aWriter.endObject();
        } else if (aNode.isArray()) {
            aWriter.beginArray();

            for (final JsonTree item : aNode) {
                write(aWriter, item);
            }

            aWriter.endArray();
        } else if (aNode.isTextual()) {
            aWriter.value(aNode.textValue());
        } else if (aNode.isBoolean()) {
            aWriter.value(aNode.asBoolean());
        } else if (aNode.isNumber()) {
            aWriter.value(aNode.decimalValue());
        } else {
            writeNull(aWriter);
        }
    }

    /**
     * Writes a null value, including its pending field name, whatever the writer's null setting is.
     *
     * @param aWriter An avaje JSON writer
     */
    private static void writeNull(final JsonWriter aWriter) {
        final boolean serializeNulls = aWriter.serializeNulls();

        aWriter.serializeNulls(true);

        try {
            aWriter.nullValue();
        } finally {
            aWriter.serializeNulls(serializeNulls);
        }
    }

}
