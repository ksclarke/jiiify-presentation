package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.avaje.json.JsonDataException;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.Annotation;

/**
 * Tests the reader that walks an already-built {@link JsonTree}.
 */
public class TreeReaderTest {

    /** A document with nested values, non-ASCII text, numbers, booleans and null. */
    private static final String DOCUMENT = "{\"text\":\"Grüße \\\"quoted\\\"\",\"numbers\":[1,-7,2.5,12345678901],"
            + "\"flags\":[true,false],\"nothing\":null,\"nested\":{\"empty\":{},\"list\":[[],{\"a\":1}]}}";

    /** A painting annotation with a label, a choice body and a target with a selector. */
    private static final String ANNOTATION = "{\"id\":\"https://example.org/anno/1\",\"type\":\"Annotation\","
            + "\"motivation\":\"painting\",\"label\":{\"de\":[\"Grüße\"]},\"body\":{\"type\":\"Choice\",\"items\":["
            + "{\"id\":\"https://example.org/a.jpg\",\"type\":\"Image\",\"format\":\"image/jpeg\",\"width\":10,"
            + "\"height\":20},{\"id\":\"https://example.org/b.jpg\",\"type\":\"Image\",\"format\":\"image/jpeg\"}]},"
            + "\"target\":{\"type\":\"SpecificResource\",\"source\":{\"id\":\"https://example.org/canvas/1\","
            + "\"type\":\"Canvas\"},\"selector\":{\"type\":\"PointSelector\",\"t\":14.5}}}";

    /** The name of the nested object field. */
    private static final String NESTED = "nested";

    /**
     * Tests that walking a tree gives the same tokens and values as avaje's own reader over the same text.
     */
    @Test
    public void testWalkMatchesTextReader() {
        final Jsonb jsonb = IIIFJsonb.standard();
        final String fromText;

        try (JsonReader reader = jsonb.reader(DOCUMENT)) {
            fromText = walk(reader);
        }

        try (TreeReader reader = new TreeReader(JsonTrees.parse(DOCUMENT))) {
            assertEquals(fromText, walk(reader));
        }
    }

    /**
     * Tests that reading a tree from a tree reader returns the same node, without copying it.
     */
    @Test
    public void testReadTakesSubtree() {
        final JsonTree root = JsonTrees.parse(DOCUMENT);

        try (TreeReader reader = new TreeReader(root)) {
            reader.beginObject();

            while (reader.hasNextField()) {
                final String name = reader.nextField();

                if (NESTED.equals(name)) {
                    assertSame(root.get(NESTED), JsonTrees.read(reader));
                } else {
                    reader.skipValue();
                }
            }

            reader.endObject();
        }
    }

    /**
     * Tests that a null check consumes the null, as avaje's own reader does.
     */
    @Test
    public void testNullCheckConsumesNull() {
        try (TreeReader reader = new TreeReader(JsonTrees.parse("[null,5]"))) {
            reader.beginArray();
            assertTrue(reader.hasNextElement());
            assertTrue(reader.isNullValue());
            assertTrue(reader.hasNextElement());
            assertFalse(reader.isNullValue());
            assertEquals(5, reader.readInt());
            assertFalse(reader.hasNextElement());
            reader.endArray();
        }
    }

    /**
     * Tests that reading a value of the wrong kind fails as a data error.
     */
    @Test(expected = JsonDataException.class)
    public void testWrongKindRejected() {
        try (TreeReader reader = new TreeReader(JsonTrees.parse("[1]"))) {
            reader.beginArray();
            reader.hasNextElement();
            reader.readString();
        }
    }

    /**
     * Tests that binding an annotation from a tree gives the same result as binding it from text.
     */
    @Test
    public void testBindMatchesText() {
        final Jsonb jsonb = IIIFJsonb.standard();
        final Annotation<?> fromText = jsonb.type(Annotation.class).fromJson(ANNOTATION);
        final Annotation<?> fromTree = JsonTrees.bind(jsonb, Annotation.class, JsonTrees.parse(ANNOTATION));

        assertEquals(jsonb.type(Annotation.class).toJson(fromText), jsonb.type(Annotation.class).toJson(fromTree));
    }

    /**
     * Walks the reader's current value using only the reader interface, recording tokens and values.
     *
     * @param aReader A JSON reader
     * @return A description of the walk
     */
    private static String walk(final JsonReader aReader) {
        final StringBuilder builder = new StringBuilder();

        walk(aReader, builder);

        return builder.toString();
    }

    /**
     * Walks the reader's current value into a builder.
     *
     * @param aReader A JSON reader
     * @param aBuilder The description being built
     */
    private static void walk(final JsonReader aReader, final StringBuilder aBuilder) {
        final Token token = aReader.currentToken();

        aBuilder.append(token).append(' ');

        switch (token) {
            case BEGIN_OBJECT -> {
                aReader.beginObject();

                while (aReader.hasNextField()) {
                    aBuilder.append(aReader.nextField()).append('=');
                    walk(aReader, aBuilder);
                }

                aReader.endObject();
            }
            case BEGIN_ARRAY -> {
                aReader.beginArray();

                while (aReader.hasNextElement()) {
                    walk(aReader, aBuilder);
                }

                aReader.endArray();
            }
            case STRING -> aBuilder.append(aReader.readString());
            case NUMBER -> aBuilder.append(aReader.readDecimal().stripTrailingZeros().toPlainString());
            case BOOLEAN -> aBuilder.append(aReader.readBoolean());
            default -> aBuilder.append(aReader.isNullValue());
        }

        aBuilder.append(';');
    }
}
