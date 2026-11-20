package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlace;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.jsonb.Jsonb;

/**
 * Checks avaje navigation place round trips against Jackson for every {@code navPlace} in the cookbook fixtures.
 */
public class CookbookNavPlaceTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /**
     * The minimum number of navigation places in the cookbook. The fixtures hold 13, so an empty sweep cannot pass.
     */
    private static final int NAV_PLACE_COUNT = 9;

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /**
     * Checks every navigation place in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookNavPlaces() throws IOException {
        int compared = 0;

        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                final JsonNode root = JSON.readTree(Files.readString(path));

                for (final JsonNode navPlace : findNavPlaces(root)) {
                    compareNavPlace(navPlace, path.toString());
                    compared++;
                }
            }
        }

        assertTrue("Expected at least " + NAV_PLACE_COUNT + " navigation places but found " + compared,
                compared >= NAV_PLACE_COUNT);
        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());
    }

    /**
     * Compares an avaje navigation place round trip with Jackson.
     *
     * @param aNode A navigation place fixture
     * @param aPath Its fixture path
     * @throws IOException If the fixture cannot be converted to JSON
     */
    private void compareNavPlace(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput = JSON.readTree(roundTripAvaje(json));
        final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, NavPlace.class)));

        if (!jacksonOutput.equals(avajeOutput)) {
            myParityFailures.add(aPath + " (jackson: " + jacksonOutput + ", avaje: " + avajeOutput + CLOSE_PAREN);
        }
    }

    /**
     * Finds every navigation place in a fixture, at any depth.
     *
     * @param aNode A fixture node
     * @return The navigation places found
     */
    private static List<JsonNode> findNavPlaces(final JsonNode aNode) {
        final List<JsonNode> found = new ArrayList<>();

        if (aNode.has(JsonKeys.NAV_PLACE)) {
            found.add(aNode.get(JsonKeys.NAV_PLACE));
        }

        for (final JsonNode child : aNode) {
            found.addAll(findNavPlaces(child));
        }

        return found;
    }

    /**
     * Reads and writes a navigation place through the avaje configuration.
     *
     * @param aJson The navigation place JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(NavPlace.class).toJson(jsonb.type(NavPlace.class).fromJson(aJson));
    }
}
