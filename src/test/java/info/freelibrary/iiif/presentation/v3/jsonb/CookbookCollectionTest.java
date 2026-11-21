package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.jsonb.TestJson;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.jsonb.Jsonb;

/**
 * Checks avaje collection round trips for every root collection in the cookbook fixtures.
 */
public class CookbookCollectionTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON key that holds the resource type. */
    private static final String TYPE = "type";

    /** The type value of a collection. */
    private static final String COLLECTION = "Collection";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /**
     * The number of fixtures whose root object is a collection. Collections nested inside other fixtures are not
     * counted, so an empty sweep cannot pass silently.
     */
    private static final int COLLECTION_COUNT = 5;

    /** Failures in the avaje output. */
    private final List<String> myFailures = new ArrayList<>();

    /**
     * Checks every root collection in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookCollections() throws IOException {
        int compared = 0;

        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                final JsonNode root = TestJson.readTree(Files.readString(path));

                if (COLLECTION.equals(root.path(TYPE).asText())) {
                    compareCollection(root, path.toString());
                    compared++;
                }
            }
        }

        assertEquals(COLLECTION_COUNT, compared);
        assertEquals(myFailures.toString(), 0, myFailures.size());
    }

    /**
     * Compares an avaje collection round trip with the original.
     *
     * @param aNode A collection fixture
     * @param aPath Its fixture path
     * @throws IOException If the fixture cannot be converted to JSON
     */
    private void compareCollection(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput;

        try {
            avajeOutput = TestJson.readTree(roundTripAvaje(json));
        } catch (final RuntimeException details) {
            myFailures.add(aPath + " (avaje: " + details.getClass().getSimpleName() + ": "
                    + details.getMessage() + CLOSE_PAREN);
            return;
        }

        if (!JsonEquivalence.equivalent(aNode, avajeOutput)) {
            myFailures.add(aPath + " (fidelity difference: " + avajeOutput + CLOSE_PAREN);
        }
    }

    /**
     * Reads and writes a collection through the avaje configuration.
     *
     * @param aJson The collection JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Collection.class).toJson(jsonb.type(Collection.class).fromJson(aJson));
    }
}
