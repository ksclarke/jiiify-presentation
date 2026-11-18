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

import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Rendering;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Checks avaje link property round trips against Jackson for every homepage, see also and rendering in the cookbook.
 */
public class CookbookLinkPropertyTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The homepage key. */
    private static final String HOMEPAGE = "homepage";

    /** The see also key. */
    private static final String SEE_ALSO = "seeAlso";

    /** The rendering key. */
    private static final String RENDERING = "rendering";

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /**
     * Checks every link property in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookLinkProperties() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(JSON.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());
    }

    /**
     * Recursively finds every homepage, see also and rendering entry.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a link property cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();
                final String key = field.getKey();

                if (HOMEPAGE.equals(key) || SEE_ALSO.equals(key) || RENDERING.equals(key)) {
                    final JsonNode value = field.getValue();
                    final List<JsonNode> entries = value.isArray() ? toList(value) : List.of(value);

                    for (int index = 0; index < entries.size(); index++) {
                        compareLink(key, entries.get(index), aPath + SLASH + key + SLASH + index);
                    }
                }

                inspect(field.getValue(), aPath + SLASH + key);
            }
        } else if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                inspect(aNode.get(index), aPath + SLASH + index);
            }
        }
    }

    /**
     * Compares one avaje link property round trip with Jackson's.
     *
     * @param aKey The link property key
     * @param aNode A link property fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareLink(final String aKey, final JsonNode aNode, final String aPath) throws IOException {
        if (!aNode.isObject()) {
            return;
        }

        final String json = aNode.toString();
        final JsonNode avajeOutput;
        final JsonNode jacksonOutput;

        if (HOMEPAGE.equals(aKey)) {
            avajeOutput = roundTripAvaje(Homepage.class, json);
            jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, Homepage.class)));
        } else if (SEE_ALSO.equals(aKey)) {
            avajeOutput = roundTripAvaje(SeeAlso.class, json);
            jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, SeeAlso.class)));
        } else {
            avajeOutput = roundTripAvaje(Rendering.class, json);
            jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, Rendering.class)));
        }

        if (!jacksonOutput.equals(avajeOutput)) {
            myParityFailures.add(aPath);
        }
    }

    /**
     * Reads a link property with avaje and writes it back as a Jackson tree.
     *
     * @param <T> A link property type
     * @param aType The link property class
     * @param aJson A link property fragment
     * @return The avaje round trip as a tree
     * @throws IOException If the output cannot be parsed as JSON
     */
    private static <T> JsonNode roundTripAvaje(final Class<T> aType, final String aJson) throws IOException {
        final T value = IIIFJsonb.standard().type(aType).fromJson(aJson);

        return JSON.readTree(IIIFJsonb.standard().type(aType).toJson(value));
    }

    /**
     * Copies a JSON array into a list of nodes.
     *
     * @param aNode A JSON array
     * @return The array's items
     */
    private static List<JsonNode> toList(final JsonNode aNode) {
        final List<JsonNode> items = new ArrayList<>();

        for (final JsonNode item : aNode) {
            items.add(item);
        }

        return items;
    }
}
