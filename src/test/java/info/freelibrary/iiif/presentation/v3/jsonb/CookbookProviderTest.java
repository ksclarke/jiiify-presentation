package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.jsonb.TestJson;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import org.junit.Test;

/**
 * Checks avaje provider round trips for every provider in the cookbook fixtures.
 */
public class CookbookProviderTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The JSON key that holds the provider field. */
    private static final String PROVIDER = "provider";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** Failures in the avaje output. */
    private final List<String> myFailures = new ArrayList<>();

    /** Fidelity differences from the original fixture. */
    private final List<String> myFidelityDifferences = new ArrayList<>();

    /**
     * Checks every provider in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookProviders() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(TestJson.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myFailures.toString(), 0, myFailures.size());
        assertEquals(myFidelityDifferences.toString(), 0, myFidelityDifferences.size());
    }

    /**
     * Recursively finds every provider object.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a provider cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();

                if (PROVIDER.equals(field.getKey())) {
                    final List<JsonNode> providers = elements(field.getValue());

                    for (int index = 0; index < providers.size(); index++) {
                        compareProvider(providers.get(index), aPath + SLASH + PROVIDER + SLASH + index);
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
     * Compares an avaje provider round trip with the original fragment.
     *
     * @param aNode A provider fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareProvider(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final String output = roundTripAvaje(json);
        final JsonNode avajeOutput;

        try {
            avajeOutput = TestJson.readTree(output);
        } catch (final IOException details) {
            myFailures.add(aPath + " (avaje output is not JSON: " + output + CLOSE_PAREN);
            return;
        }

        if (!JsonEquivalence.equivalent(aNode, avajeOutput)) {
            myFidelityDifferences.add(aPath);
        }
    }

    /**
     * Gets the providers in a field that may hold a single provider or an array of them.
     *
     * @param aNode The provider field value
     * @return The provider objects
     */
    private static List<JsonNode> elements(final JsonNode aNode) {
        final List<JsonNode> items = new ArrayList<>();

        if (aNode.isArray()) {
            aNode.forEach(items::add);
        } else {
            items.add(aNode);
        }

        return items;
    }

    /**
     * Reads and writes a provider through the avaje configuration.
     *
     * @param aJson The provider JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Provider.class).toJson(jsonb.type(Provider.class).fromJson(aJson));
    }
}
