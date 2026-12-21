package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.avaje.json.JsonReader;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.properties.Label;

/**
 * Tests that a nested avaje parse, started while an outer reader is still active, leaves the outer reader intact.
 */
public class NestedParseTest {

    /** The first field name. */
    private static final String FIRST = "first";

    /** The second field name. */
    private static final String SECOND = "second";

    /** The outer document. */
    private static final String OUTER = "{\"" + FIRST + "\":\"one\",\"" + SECOND + "\":\"two\"}";

    /** The nested document. */
    private static final String NESTED = "{\"en\":[\"A label that is long enough to overwrite the buffer\"]}";

    /**
     * Tests that the outer reader can continue after a nested parse on the same thread.
     */
    @Test
    public void testOuterReaderSurvivesNestedParse() {
        final Jsonb jsonb = IIIFJsonb.standard();

        try (JsonReader reader = jsonb.reader(OUTER)) {
            reader.beginObject();
            assertTrue(reader.hasNextField());
            assertEquals(FIRST, reader.nextField());
            assertEquals("one", reader.readString());

            final Label label = jsonb.type(Label.class).fromJson(NESTED);

            assertEquals(1, label.getI18ns().size());
            assertTrue(reader.hasNextField());
            assertEquals(SECOND, reader.nextField());
            assertEquals("two", reader.readString());
            reader.endObject();
        }
    }
}
