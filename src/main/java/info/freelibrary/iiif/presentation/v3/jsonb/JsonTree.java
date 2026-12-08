package info.freelibrary.iiif.presentation.v3.jsonb;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import info.freelibrary.util.warnings.JDK;
import info.freelibrary.util.warnings.PMD;

/**
 * An immutable-by-convention JSON tree used by the avaje code in place of a Jackson {@code JsonNode}. It offers the
 * subset of node behaviour the adapters rely on, and it keeps the avaje code free of Jackson.
 */
@SuppressWarnings({ PMD.TOO_MANY_METHODS, PMD.CYCLOMATIC_COMPLEXITY })
final class JsonTree implements Iterable<JsonTree> {

    /** The kinds of JSON value a tree node can hold. */
    enum Kind {

        /** A JSON object. */
        OBJECT,

        /** A JSON array. */
        ARRAY,

        /** A JSON string. */
        STRING,

        /** A JSON number. */
        NUMBER,

        /** A JSON boolean. */
        BOOLEAN,

        /** JSON null. */
        NULL,

        /** A value that isn't present. */
        MISSING
    }

    /** The JSON text for null. */
    private static final String NULL_TEXT = "null";

    /** The first character that can appear in a JSON string without an escape. */
    private static final char FIRST_PLAIN = ' ';

    /** The JSON string delimiter. */
    private static final char QUOTE = '"';

    /** The JSON escape character. */
    private static final char BACKSLASH = '\\';

    /** The escapes for the control characters, indexed by character. */
    private static final String[] CONTROL_ESCAPES = controlEscapes();

    /** The node returned for a path that doesn't exist. */
    private static final JsonTree MISSING_NODE = new JsonTree(Kind.MISSING, null);

    /** The shared null node. */
    private static final JsonTree NULL_NODE = new JsonTree(Kind.NULL, null);

    /** The kind of this node. */
    private final Kind myKind;

    /** The scalar value of this node, or the map or list for an object or array. */
    private final Object myValue;

    /**
     * Creates a node.
     *
     * @param aKind The kind of node
     * @param aValue The scalar value, or the container for an object or array
     */
    private JsonTree(final Kind aKind, final Object aValue) {
        myKind = aKind;
        myValue = aValue;
    }

    /**
     * Creates an empty object node.
     *
     * @return A new object node
     */
    static JsonTree object() {
        return new JsonTree(Kind.OBJECT, new LinkedHashMap<>());
    }

    /**
     * Creates an empty array node.
     *
     * @return A new array node
     */
    static JsonTree array() {
        return new JsonTree(Kind.ARRAY, new ArrayList<>());
    }

    /**
     * Creates a string node.
     *
     * @param aText A string value
     * @return A new string node
     */
    static JsonTree text(final String aText) {
        return new JsonTree(Kind.STRING, aText);
    }

    /**
     * Creates a boolean node.
     *
     * @param aValue A boolean value
     * @return A new boolean node
     */
    static JsonTree bool(final boolean aValue) {
        return new JsonTree(Kind.BOOLEAN, aValue);
    }

    /**
     * Returns the shared null node.
     *
     * @return The null node
     */
    static JsonTree nullNode() {
        return NULL_NODE;
    }

    /**
     * Returns the node for a path that doesn't exist.
     *
     * @return The missing node
     */
    static JsonTree missing() {
        return MISSING_NODE;
    }

    /**
     * Creates a number node from a decimal value. Integral values are stored as the narrowest exact integer type, and
     * other values as a double, as the Jackson bridge did.
     *
     * @param aNumber A decimal value
     * @return A new number node
     */
    static JsonTree number(final BigDecimal aNumber) {
        if (aNumber.scale() <= 0 || aNumber.stripTrailingZeros().scale() <= 0) {
            try {
                return new JsonTree(Kind.NUMBER, aNumber.intValueExact());
            } catch (final ArithmeticException details) {
                try {
                    return new JsonTree(Kind.NUMBER, aNumber.longValueExact());
                } catch (final ArithmeticException moreDetails) {
                    return new JsonTree(Kind.NUMBER, aNumber.toBigIntegerExact());
                }
            }
        }

        return new JsonTree(Kind.NUMBER, aNumber.doubleValue());
    }

    /**
     * Returns the kind of this node.
     *
     * @return The kind
     */
    Kind kind() {
        return myKind;
    }

    /**
     * Whether this node is an object.
     *
     * @return True if this node is an object
     */
    boolean isObject() {
        return myKind == Kind.OBJECT;
    }

    /**
     * Whether this node is an array.
     *
     * @return True if this node is an array
     */
    boolean isArray() {
        return myKind == Kind.ARRAY;
    }

    /**
     * Whether this node is a string.
     *
     * @return True if this node is a string
     */
    boolean isTextual() {
        return myKind == Kind.STRING;
    }

    /**
     * Whether this node is a number.
     *
     * @return True if this node is a number
     */
    boolean isNumber() {
        return myKind == Kind.NUMBER;
    }

    /**
     * Whether this node is a boolean.
     *
     * @return True if this node is a boolean
     */
    boolean isBoolean() {
        return myKind == Kind.BOOLEAN;
    }

    /**
     * Whether this node is JSON null.
     *
     * @return True if this node is null
     */
    boolean isNull() {
        return myKind == Kind.NULL;
    }

    /**
     * Whether this node is the missing node.
     *
     * @return True if this node is missing
     */
    boolean isMissingNode() {
        return myKind == Kind.MISSING;
    }

    /**
     * Whether this node holds a scalar value, including null.
     *
     * @return True if this node is a scalar
     */
    boolean isValueNode() {
        return myKind != Kind.OBJECT && myKind != Kind.ARRAY && myKind != Kind.MISSING;
    }

    /**
     * Returns the number of fields or elements in an object or array.
     *
     * @return The size, or zero for a scalar
     */
    int size() {
        if (myValue instanceof Map<?, ?> map) {
            return map.size();
        } else if (myValue instanceof List<?> list) {
            return list.size();
        }

        return 0;
    }

    /**
     * Whether an object or array has no fields or elements.
     *
     * @return True if this node has no children
     */
    boolean isEmpty() {
        return size() == 0;
    }

    /**
     * Returns a field of an object.
     *
     * @param aName A field name
     * @return The field's node, or null if this isn't an object or the field is absent
     */
    JsonTree get(final String aName) {
        return myValue instanceof Map<?, ?> map ? (JsonTree) map.get(aName) : null;
    }

    /**
     * Returns an element of an array.
     *
     * @param aIndex An element index
     * @return The element's node, or null if this isn't an array or the index is out of range
     */
    JsonTree get(final int aIndex) {
        if (myValue instanceof List<?> list && aIndex >= 0 && aIndex < list.size()) {
            return (JsonTree) list.get(aIndex);
        }

        return null;
    }

    /**
     * Returns a field of an object, or the missing node if the field is absent.
     *
     * @param aName A field name
     * @return The field's node, or the missing node
     */
    JsonTree path(final String aName) {
        final JsonTree value = get(aName);

        return value == null ? MISSING_NODE : value;
    }

    /**
     * Returns an element of an array, or the missing node if the element is absent.
     *
     * @param aIndex An element index
     * @return The element's node, or the missing node
     */
    JsonTree path(final int aIndex) {
        final JsonTree value = get(aIndex);

        return value == null ? MISSING_NODE : value;
    }

    /**
     * Whether an object has a field.
     *
     * @param aName A field name
     * @return True if the field is present
     */
    boolean has(final String aName) {
        return get(aName) != null;
    }

    /**
     * Returns the fields of an object, in insertion order.
     *
     * @return An iterator over the field names and their nodes, empty for a non-object
     */
    Iterator<Map.Entry<String, JsonTree>> fields() {
        if (myValue instanceof Map<?, ?> map) {
            @SuppressWarnings(JDK.UNCHECKED)
            final Map<String, JsonTree> fields = (Map<String, JsonTree>) map;

            return Collections.unmodifiableMap(fields).entrySet().iterator();
        }

        return Collections.emptyIterator();
    }

    /**
     * Returns the elements of an array, or the values of an object, in order.
     *
     * @return An iterator over the children
     */
    @Override
    public Iterator<JsonTree> iterator() {
        if (myValue instanceof Map<?, ?> map) {
            @SuppressWarnings(JDK.UNCHECKED)
            final Map<String, JsonTree> fields = (Map<String, JsonTree>) map;

            return Collections.unmodifiableCollection(fields.values()).iterator();
        } else if (myValue instanceof List<?> list) {
            @SuppressWarnings(JDK.UNCHECKED)
            final List<JsonTree> elements = (List<JsonTree>) list;

            return Collections.unmodifiableList(elements).iterator();
        }

        return Collections.emptyIterator();
    }

    /**
     * Sets a field on an object.
     *
     * @param aName A field name
     * @param aValue The field's node
     * @return This object node
     * @throws IllegalStateException If this node isn't an object
     */
    JsonTree set(final String aName, final JsonTree aValue) {
        getObject().put(aName, aValue);

        return this;
    }

    /**
     * Sets a string field on an object.
     *
     * @param aName A field name
     * @param aText A string value
     * @return This object node
     * @throws IllegalStateException If this node isn't an object
     */
    JsonTree put(final String aName, final String aText) {
        return set(aName, text(aText));
    }

    /**
     * Removes a field from an object.
     *
     * @param aName A field name
     * @return This object node
     */
    JsonTree remove(final String aName) {
        if (myValue instanceof Map<?, ?> map) {
            map.remove(aName);
        }

        return this;
    }

    /**
     * Appends an element to an array.
     *
     * @param aValue The element's node
     * @return This array node
     * @throws IllegalStateException If this node isn't an array
     */
    JsonTree add(final JsonTree aValue) {
        getArray().add(aValue);

        return this;
    }

    /**
     * Returns the text of a string node.
     *
     * @return The string, or null if this node isn't a string
     */
    String textValue() {
        return myKind == Kind.STRING ? (String) myValue : null;
    }

    /**
     * Returns this node's value as text, following the conventions of the Jackson tree this replaces: scalars give
     * their value, null gives {@code null}, and containers and missing nodes give an empty string.
     *
     * @return The text
     */
    String asText() {
        return switch (myKind) {
            case STRING, NUMBER, BOOLEAN -> String.valueOf(myValue);
            case NULL -> NULL_TEXT;
            default -> "";
        };
    }

    /**
     * Returns this node's value as text, or a default for a null or missing node.
     *
     * @param aDefault The value to return for a null or missing node
     * @return The text, or the default
     */
    String asText(final String aDefault) {
        return myKind == Kind.NULL || myKind == Kind.MISSING ? aDefault : asText();
    }

    /**
     * Returns this node's value as a double. Numbers give their value, numeric strings are parsed, booleans give one
     * or zero, and anything else gives zero.
     *
     * @return The double value
     */
    double asDouble() {
        return switch (myKind) {
            case NUMBER -> ((Number) myValue).doubleValue();
            case BOOLEAN -> (Boolean) myValue ? 1D : 0D;
            case STRING -> parseDouble((String) myValue);
            default -> 0D;
        };
    }

    /**
     * Parses text as a double, as Jackson's text node does.
     *
     * @param aText Some text
     * @return The parsed value, or zero if the text isn't a number
     */
    private static double parseDouble(final String aText) {
        try {
            return Double.parseDouble(aText.trim());
        } catch (final NumberFormatException details) {
            return 0D;
        }
    }

    /**
     * Returns this node's value as a boolean.
     *
     * @return The boolean value, or false if this node isn't a boolean or a true string
     */
    boolean asBoolean() {
        return myKind == Kind.BOOLEAN ? (Boolean) myValue : "true".equals(textValue());
    }

    /**
     * Returns this node's value as an integer.
     *
     * @return The integer value, or zero if the node isn't a number
     */
    int asInt() {
        return asInt(0);
    }

    /**
     * Returns this node's value as an integer.
     *
     * @param aDefault The value to return if the node isn't a number
     * @return The integer value, or the default if the node isn't a number
     */
    int asInt(final int aDefault) {
        return myKind == Kind.NUMBER ? ((Number) myValue).intValue() : aDefault;
    }

    /**
     * Returns this node's value as a decimal.
     *
     * @return The decimal value
     * @throws IllegalStateException If this node isn't a number
     */
    BigDecimal decimalValue() {
        if (myKind != Kind.NUMBER) {
            throw new IllegalStateException("Not a number: " + myKind);
        }

        return new BigDecimal(myValue.toString());
    }

    /**
     * Returns this node's value as a float.
     *
     * @return The float value, or zero if the node isn't a number
     */
    float floatValue() {
        return myKind == Kind.NUMBER ? ((Number) myValue).floatValue() : 0F;
    }

    /**
     * Whether another node holds the same JSON value. Objects are equal when they have the same fields with equal
     * values, in any order; arrays when their elements are equal in order. As in Jackson's tree, an integer and a
     * decimal number aren't equal even if their values are.
     *
     * @param aObject Another object
     * @return True if the object is a node with the same value
     */
    @Override
    public boolean equals(final Object aObject) {
        if (this == aObject) {
            return true;
        }

        if (!(aObject instanceof final JsonTree other) || myKind != other.myKind) {
            return false;
        }

        // Integral numbers may be stored as different integer types, so numbers are compared by their text; a decimal's
        // text always has a point or exponent, so it never matches an integer's
        return myKind == Kind.NUMBER ? asText().equals(other.asText()) : Objects.equals(myValue, other.myValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(myKind, myKind == Kind.NUMBER ? asText() : myValue);
    }

    /**
     * Returns this node as a compact JSON string.
     *
     * @return The JSON text
     */
    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();

        append(builder);

        return builder.toString();
    }

    /**
     * Appends this node's compact JSON to a builder.
     *
     * @param aBuilder A string builder
     */
    private void append(final StringBuilder aBuilder) {
        switch (myKind) {
            case OBJECT -> appendObject(aBuilder);
            case ARRAY -> appendArray(aBuilder);
            case STRING -> appendString(aBuilder, (String) myValue);
            case NUMBER, BOOLEAN -> aBuilder.append(myValue);
            default -> aBuilder.append(NULL_TEXT);
        }
    }

    /**
     * Appends an object's compact JSON to a builder.
     *
     * @param aBuilder A string builder
     */
    private void appendObject(final StringBuilder aBuilder) {
        aBuilder.append('{');

        boolean first = true;

        for (final Map.Entry<String, JsonTree> field : getObject().entrySet()) {
            if (!first) {
                aBuilder.append(',');
            }

            appendString(aBuilder, field.getKey());
            aBuilder.append(':');
            field.getValue().append(aBuilder);
            first = false;
        }

        aBuilder.append('}');
    }

    /**
     * Appends an array's compact JSON to a builder.
     *
     * @param aBuilder A string builder
     */
    private void appendArray(final StringBuilder aBuilder) {
        aBuilder.append('[');

        boolean first = true;

        for (final JsonTree element : this) {
            if (!first) {
                aBuilder.append(',');
            }

            element.append(aBuilder);
            first = false;
        }

        aBuilder.append(']');
    }

    /**
     * Appends a quoted and escaped JSON string to a builder.
     *
     * @param aBuilder A string builder
     * @param aText The text to append
     */
    private static void appendString(final StringBuilder aBuilder, final String aText) {
        aBuilder.append(QUOTE);

        for (int index = 0; index < aText.length(); index++) {
            final char character = aText.charAt(index);

            if (character < FIRST_PLAIN) {
                aBuilder.append(CONTROL_ESCAPES[character]);
            } else if (character == QUOTE || character == BACKSLASH) {
                aBuilder.append(BACKSLASH).append(character);
            } else {
                aBuilder.append(character);
            }
        }

        aBuilder.append(QUOTE);
    }

    /**
     * Builds the escapes for the control characters: the short forms where JSON has them, else a Unicode escape.
     *
     * @return The escapes, indexed by character
     */
    private static String[] controlEscapes() {
        final String[] escapes = new String[FIRST_PLAIN];

        for (int index = 0; index < escapes.length; index++) {
            escapes[index] = String.format("\\u%04x", index);
        }

        escapes['\n'] = "\\n";
        escapes['\r'] = "\\r";
        escapes['\t'] = "\\t";
        escapes['\b'] = "\\b";
        escapes['\f'] = "\\f";

        return escapes;
    }

    /**
     * Returns the object's field map.
     *
     * @return The fields
     * @throws IllegalStateException If this node isn't an object
     */
    @SuppressWarnings(JDK.UNCHECKED)
    private Map<String, JsonTree> getObject() {
        if (myValue instanceof Map<?, ?>) {
            return (Map<String, JsonTree>) myValue;
        }

        throw new IllegalStateException("Not an object: " + myKind);
    }

    /**
     * Returns the array's element list.
     *
     * @return The elements
     * @throws IllegalStateException If this node isn't an array
     */
    @SuppressWarnings(JDK.UNCHECKED)
    private List<JsonTree> getArray() {
        if (myValue instanceof List<?>) {
            return (List<JsonTree>) myValue;
        }

        throw new IllegalStateException("Not an array: " + myKind);
    }
}
