package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import io.avaje.jsonb.Jsonb;

/**
 * Checks avaje range round trips against Jackson for every range in the cookbook fixtures.
 */
public class CookbookRangeTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The JSON key that holds a manifest's ranges. */
    private static final String STRUCTURES = "structures";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** The opening of the avaje diagnostic label. */
    private static final String AVAJE_LABEL = " (avaje: ";

    /** The number of ranges that the sweep must find, so an empty sweep cannot pass. */
    private static final int MINIMUM_RANGES = 8;

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Ranges that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /** The number of ranges checked. */
    private int myChecked;

    /**
     * Checks every range in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookRanges() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(JSON.readTree(Files.readString(path)), path.toString());
            }
        }

        assertTrue("Expected at least " + MINIMUM_RANGES + " ranges but found " + myChecked,
                myChecked >= MINIMUM_RANGES);
        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook ranges unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Recursively finds every range in a manifest's structures.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a range cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();

                if (STRUCTURES.equals(field.getKey()) && field.getValue().isArray()) {
                    for (int index = 0; index < field.getValue().size(); index++) {
                        compareRange(field.getValue().get(index), aPath + SLASH + STRUCTURES + SLASH + index);
                    }
                }

                inspect(field.getValue(), aPath + SLASH + field.getKey());
            }
        } else if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                inspect(aNode.get(index), aPath + SLASH + index);
            }
        }
    }

    /**
     * Compares an avaje range round trip with Jackson.
     *
     * @param aNode A range fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareRange(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput;

        myChecked++;

        try {
            avajeOutput = JSON.readTree(roundTripAvaje(json));
        } catch (final RuntimeException details) {
            myParityFailures.add(aPath + AVAJE_LABEL + details.getClass().getSimpleName() + ": "
                    + details.getMessage() + CLOSE_PAREN);
            return;
        }

        try {
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, Range.class)));

            if (!jacksonOutput.equals(avajeOutput)) {
                myParityFailures.add(aPath + AVAJE_LABEL + avajeOutput + CLOSE_PAREN);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (range: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }

    /**
     * Reads and writes a range through the avaje configuration.
     *
     * @param aJson The range JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Range.class).toJson(jsonb.type(Range.class).fromJson(aJson));
    }
}
