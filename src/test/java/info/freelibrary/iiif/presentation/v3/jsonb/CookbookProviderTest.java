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
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import org.junit.Test;

/**
 * Checks avaje provider round trips against Jackson for every provider in the cookbook fixtures.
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

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Fidelity differences from the original fixture, retained as diagnostic output. */
    private final List<String> myFidelityDifferences = new ArrayList<>();

    /** Providers that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /**
     * Checks every provider in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookProviders() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(JSON.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myFidelityDifferences.isEmpty()) {
            System.err.println("Cookbook provider fidelity differences: " + myFidelityDifferences);
        }

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook provider unsupported by the Jackson baseline: " + myJacksonGaps);
        }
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
     * Compares an avaje provider round trip with Jackson and the original fragment.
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
            avajeOutput = JSON.readTree(output);
        } catch (final IOException details) {
            myParityFailures.add(aPath + " (avaje output is not JSON: " + output + CLOSE_PAREN);
            return;
        }

        if (!aNode.equals(avajeOutput)) {
            myFidelityDifferences.add(aPath);
        }

        try {
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json,
                    Provider.class)));

            if (!withoutLogoFormats(jacksonOutput).equals(withoutLogoFormats(avajeOutput))) {
                myParityFailures.add(aPath);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (provider: " + details.getClass().getSimpleName() + CLOSE_PAREN);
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
     * Copies a provider tree without the logo formats, which the public constructor guesses from the logo identifier's
     * extension and which Jackson does not add.
     *
     * @param aNode A provider tree
     * @return A copy of the tree with the logo formats removed
     */
    private static JsonNode withoutLogoFormats(final JsonNode aNode) {
        final ObjectNode copy = ((ObjectNode) aNode).deepCopy();
        final JsonNode logos = copy.get(JsonKeys.LOGO);

        if (logos != null) {
            for (final JsonNode logo : logos) {
                ((ObjectNode) logo).remove(JsonKeys.FORMAT);
            }
        }

        return copy;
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
