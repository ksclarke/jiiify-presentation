package info.freelibrary.iiif.presentation.v3.utils.json;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Base64;

import io.avaje.json.JsonReader;
import io.avaje.json.PropertyNames;

import info.freelibrary.util.warnings.PMD;

/**
 * An avaje {@link JsonReader} that walks a {@link JsonTree} that has already been built. Adapters that read a value
 * into a tree first can pass parts of it on to other registered adapters through this reader, instead of writing the
 * part out as text and parsing it again. {@link JsonTrees#read(JsonReader)} takes the reader's current subtree as it
 * is, so a tree is never copied. As with avaje's own reader, a null check consumes the null it finds, and reading a
 * value of the wrong kind is a {@link io.avaje.json.JsonDataException}.
 */
@SuppressWarnings(PMD.TOO_MANY_METHODS)
final class TreeReader implements JsonReader {

    /** The reader's position in the tree. */
    private final TreeCursor myCursor;

    /**
     * Creates a reader positioned at the root of a tree.
     *
     * @param aRoot A JSON tree
     */
    TreeReader(final JsonTree aRoot) {
        myCursor = new TreeCursor(aRoot);
    }

    /**
     * Returns the subtree the reader is positioned at, and moves past it.
     *
     * @return The current subtree
     */
    JsonTree takeTree() {
        return myCursor.take();
    }

    @Override
    public <T> T unwrap(final Class<T> aType) {
        if (aType.isInstance(this)) {
            return aType.cast(this);
        }

        throw new IllegalArgumentException("A tree reader can't be unwrapped to: " + aType.getName());
    }

    @Override
    public void beginArray() {
        myCursor.open(JsonTree.Kind.ARRAY);
    }

    @Override
    public void endArray() {
        myCursor.close();
    }

    @Override
    public boolean hasNextElement() {
        return myCursor.hasNextElement();
    }

    @Override
    public void beginObject(final PropertyNames aNames) {
        beginObject();
    }

    @Override
    public void beginObject() {
        myCursor.open(JsonTree.Kind.OBJECT);
    }

    @Override
    public void endObject() {
        myCursor.close();
    }

    @Override
    public boolean hasNextField() {
        return myCursor.hasNextField();
    }

    @Override
    public String nextField() {
        return myCursor.nextField();
    }

    @Override
    public boolean isNullValue() {
        if (myCursor.peek().isNull()) {
            myCursor.take();
            return true;
        }

        return false;
    }

    @Override
    public boolean readBoolean() {
        return myCursor.take(JsonTree.Kind.BOOLEAN).asBoolean();
    }

    @Override
    public int readInt() {
        return number().intValueExact();
    }

    @Override
    public long readLong() {
        return number().longValueExact();
    }

    @Override
    public double readDouble() {
        return number().doubleValue();
    }

    @Override
    public BigDecimal readDecimal() {
        return number();
    }

    @Override
    public BigInteger readBigInteger() {
        return number().toBigIntegerExact();
    }

    @Override
    public String readString() {
        return myCursor.take(JsonTree.Kind.STRING).textValue();
    }

    @Override
    public byte[] readBinary() {
        return Base64.getDecoder().decode(readString());
    }

    @Override
    public String readRaw() {
        return myCursor.take().toString();
    }

    @Override
    public String location() {
        return TreeCursor.LOCATION;
    }

    @Override
    public Token currentToken() {
        return switch (myCursor.peek().kind()) {
            case OBJECT -> Token.BEGIN_OBJECT;
            case ARRAY -> Token.BEGIN_ARRAY;
            case STRING -> Token.STRING;
            case NUMBER -> Token.NUMBER;
            case BOOLEAN -> Token.BOOLEAN;
            default -> Token.NULL;
        };
    }

    @Override
    public void close() {
        myCursor.clear();
    }

    @Override
    public void skipValue() {
        myCursor.take();
    }

    @Override
    public void unmappedField(final String aFieldName) {
        // Unknown fields are skipped by the adapters, so there is nothing to record
    }

    /**
     * Reads the current value as a number.
     *
     * @return The number
     */
    private BigDecimal number() {
        return myCursor.take(JsonTree.Kind.NUMBER).decimalValue();
    }
}
