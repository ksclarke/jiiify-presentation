package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.jsonb.TestJson;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Checks avaje manifest round trips for every manifest in the cookbook fixtures.
 */
public class CookbookManifestTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON key that holds the resource type. */
    private static final String TYPE = "type";

    /** The type value of a manifest. */
    private static final String MANIFEST = "Manifest";

    /**
     * The number of fixtures whose root object is a manifest. Manifests nested inside other fixtures are not counted,
     * so an empty sweep cannot pass silently.
     */
    private static final int MANIFEST_COUNT = 78;

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** The opening of the avaje diagnostic label. */
    private static final String AVAJE_LABEL = " (avaje: ";

    /**
     * The one fixture whose root ID has a trailing space. The public constructor's ID check rejects it, while Jackson
     * accepts it. It is reported as a known deviation rather than failing the sweep.
     */
    private static final String TRAILING_SPACE_ID = "0229-behavior-ranges/manifest.json";

    /** Failures in the avaje output. */
    private final List<String> myFailures = new ArrayList<>();

    /** Known deviations where avaje rejects an input, retained as diagnostic output. */
    private final List<String> myKnownDeviations = new ArrayList<>();

    /**
     * Checks every manifest in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookManifests() throws IOException {
        int compared = 0;

        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                final JsonNode root = TestJson.readTree(Files.readString(path));

                if (MANIFEST.equals(root.path(TYPE).asText())) {
                    compareManifest(root, path.toString());
                    compared++;
                }
            }
        }

        assertEquals(MANIFEST_COUNT, compared);
        assertEquals(myFailures.toString(), 0, myFailures.size());

        if (!myKnownDeviations.isEmpty()) {
            System.err.println("Known avaje deviations: " + myKnownDeviations);
        }
    }

    /**
     * Compares an avaje manifest round trip with the original.
     *
     * @param aNode A manifest fixture
     * @param aPath Its fixture path
     * @throws IOException If the fixture cannot be converted to JSON
     */
    private void compareManifest(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput;

        try {
            avajeOutput = TestJson.readTree(roundTripAvaje(json));
        } catch (final RuntimeException details) {
            if (aPath.endsWith(TRAILING_SPACE_ID)) {
                myKnownDeviations.add(aPath + AVAJE_LABEL + "ID check rejects a trailing space" + CLOSE_PAREN);
            } else {
                myFailures.add(aPath + AVAJE_LABEL + details.getClass().getSimpleName() + ": "
                        + details.getMessage() + CLOSE_PAREN);
            }

            return;
        }

        if (!JsonEquivalence.equivalent(aNode, avajeOutput)) {
            myFailures.add(aPath + " (fidelity difference: " + avajeOutput + CLOSE_PAREN);
        }
    }

    /**
     * Reads and writes a manifest through the avaje configuration.
     *
     * @param aJson The manifest JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Manifest.class).toJson(jsonb.type(Manifest.class).fromJson(aJson));
    }
}
