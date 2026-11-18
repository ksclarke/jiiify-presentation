package info.freelibrary.iiif.presentation.v3.jsonb;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.json.ContextFilterProvider;

/**
 * A temporary adapter that delegates an out-of-scope type to Jackson.
 *
 * @param <T> The bridged model type
 */
public final class JacksonBridgeAdapter<T> implements JsonAdapter<T> {

    /** A compact Jackson writer for values that keep their context. */
    private static final ObjectWriter WRITER = JSON.getWriter().without(SerializationFeature.INDENT_OUTPUT);

    /** A compact Jackson writer for embedded values that omit their context. */
    private static final ObjectWriter CONTEXT_FREE_WRITER = WRITER.with(new ContextFilterProvider());

    /** The model type handled by this bridge. */
    private final Class<T> myType;

    /**
     * Creates a bridge for the supplied model type.
     *
     * @param aType A model type
     */
    public JacksonBridgeAdapter(final Class<T> aType) {
        myType = aType;
    }

    @Override
    public T fromJson(final JsonReader aReader) {
        return treeToValue(readTree(aReader), myType);
    }

    /**
     * Streams the reader's current value into a Jackson tree.
     *
     * @param aReader An avaje JSON reader
     * @return A Jackson tree for the current value
     */
    static JsonNode readTree(final JsonReader aReader) {
        final JsonNodeFactory factory = JsonNodeFactory.instance;
        final Token token = aReader.currentToken();

        return switch (token) {
            case BEGIN_OBJECT -> {
                final ObjectNode object = factory.objectNode();

                aReader.beginObject();

                while (aReader.hasNextField()) {
                    final String field = aReader.nextField();
                    object.set(field, readTree(aReader));
                }

                aReader.endObject();
                yield object;
            }
            case BEGIN_ARRAY -> {
                final ArrayNode array = factory.arrayNode();

                aReader.beginArray();

                while (aReader.hasNextElement()) {
                    array.add(readTree(aReader));
                }

                aReader.endArray();
                yield array;
            }
            case STRING -> factory.textNode(aReader.readString());
            case NUMBER -> numberNode(aReader.readDecimal());
            case BOOLEAN -> factory.booleanNode(aReader.readBoolean());
            case NULL -> {
                aReader.skipValue();
                yield factory.nullNode();
            }
        };
    }

    /**
     * Binds a Jackson tree to the supplied model type.
     *
     * @param <T> A model type
     * @param aNode A Jackson tree
     * @param aType The model type
     * @return A model object
     * @throws IllegalArgumentException If the tree cannot be bound to the model type
     */
    static <T> T treeToValue(final JsonNode aNode, final Class<T> aType) {
        try {
            return JSON.treeToValue(aNode, aType);
        } catch (final JsonProcessingException details) {
            throw new IllegalArgumentException(details);
        }
    }

    /**
     * Creates the narrowest Jackson number node for a decimal value.
     *
     * @param aNumber A decimal value
     * @return A Jackson number node
     */
    private static JsonNode numberNode(final BigDecimal aNumber) {
        final JsonNodeFactory factory = JsonNodeFactory.instance;

        if (aNumber.scale() <= 0 || aNumber.stripTrailingZeros().scale() <= 0) {
            try {
                return factory.numberNode(aNumber.intValueExact());
            } catch (final ArithmeticException details) {
                try {
                    return factory.numberNode(aNumber.longValueExact());
                } catch (final ArithmeticException moreDetails) {
                    return factory.numberNode(aNumber.toBigIntegerExact());
                }
            }
        }

        return factory.numberNode(aNumber.doubleValue());
    }

    @Override
    public void toJson(final JsonWriter aWriter, final T aValue) {
        writeRaw(aWriter, aValue, false, false);
    }

    /**
     * Reads raw JSON into the supplied model type using Jackson.
     *
     * @param <T> A model type
     * @param aJson A raw JSON value
     * @param aType The model type
     * @return A model object
     */
    public static <T> T readValue(final String aJson, final Class<T> aType) {
        return JSON.readValue(aJson, aType);
    }

    /**
     * Writes a value as raw JSON, optionally suppressing its context.
     *
     * @param aWriter An avaje JSON writer
     * @param aValue A model value
     * @param aIgnoreContext Whether to omit the value's context
     * @param aUseURIs Whether eligible references should be written as URI strings
     * @throws IllegalStateException If Jackson cannot serialize the value
     */
    public static void writeRaw(final JsonWriter aWriter, final Object aValue, final boolean aIgnoreContext,
            final boolean aUseURIs) {
        if (aValue == null) {
            aWriter.nullValue();
            return;
        }

        final ObjectWriter objectWriter = (aIgnoreContext ? CONTEXT_FREE_WRITER : WRITER)
                .forType(aValue.getClass()).withAttribute(JSON.URI_LINKS, aUseURIs);

        try {
            writeTree(aWriter, JSON.readTree(objectWriter.writeValueAsString(aValue)));
        } catch (final IOException details) {
            throw new IllegalStateException(details);
        }
    }

    /**
     * Writes a Jackson tree with the typed avaje writer methods. Unlike {@code rawValue}, this keeps non-ASCII text
     * intact.
     *
     * @param aWriter An avaje JSON writer
     * @param aNode A Jackson tree
     */
    static void writeTree(final JsonWriter aWriter, final JsonNode aNode) {
        if (aNode.isObject()) {
            aWriter.beginObject();

            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();

                aWriter.name(field.getKey());
                writeTree(aWriter, field.getValue());
            }

            aWriter.endObject();
        } else if (aNode.isArray()) {
            aWriter.beginArray();

            for (final JsonNode item : aNode) {
                writeTree(aWriter, item);
            }

            aWriter.endArray();
        } else if (aNode.isTextual()) {
            aWriter.value(aNode.asText());
        } else if (aNode.isBoolean()) {
            aWriter.value(aNode.asBoolean());
        } else if (aNode.isNumber()) {
            aWriter.value(aNode.decimalValue());
        } else {
            aWriter.nullValue();
        }
    }
}
