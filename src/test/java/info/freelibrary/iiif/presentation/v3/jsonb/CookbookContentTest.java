package info.freelibrary.iiif.presentation.v3.jsonb;

import static info.freelibrary.util.Constants.*;
import static org.junit.Assert.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Checks avaje content resource round trips against Jackson for every image, video, sound, text, dataset and model
 * resource in the cookbook fixtures.
 */
public class CookbookContentTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON key that holds an object's type. */
    private static final String TYPE = "type";

    /** The content types covered by the native content adapter. */
    private static final Set<String> CONTENT_TYPES = Set.of("Image", "Video", "Sound", "Text", "Dataset", "Model");

    /** The fields that hold content resources, as opposed to link properties that share a type name. */
    private static final Set<String> CONTENT_FIELDS = Set.of("body", "source", "thumbnail", "logo");

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Fidelity differences from the original fixture, retained as diagnostic output. */
    private final List<String> myFidelityDifferences = new ArrayList<>();

    /** Content resources that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /**
     * Checks every content resource in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookContent() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(JSON.readTree(Files.readString(path)), path.toString(), false);
            }
        }

        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myFidelityDifferences.isEmpty()) {
            System.err.println("Cookbook content fidelity differences: " + myFidelityDifferences);
        }

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook content unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Recursively finds every content resource object.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @param aInContent Whether the node sits under a field that holds content resources
     * @throws IOException If a resource cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath, final boolean aInContent) throws IOException {
        if (aNode.isObject()) {
            final JsonNode type = aNode.get(TYPE);

            if (aInContent && type != null && CONTENT_TYPES.contains(type.asText())) {
                compareContent(aNode, aPath);
            }

            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();
                final boolean content = CONTENT_FIELDS.contains(field.getKey());

                inspect(field.getValue(), aPath + SLASH + field.getKey(), content);
            }
        } else if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                inspect(aNode.get(index), aPath + SLASH + index, aInContent);
            }
        }
    }

    /**
     * Compares an avaje content round trip with Jackson and the original fragment.
     *
     * @param aNode A content resource fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareContent(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final Class<?> type = ContentResourceFactory.classOf(aNode.get(TYPE).asText());
        final String output = roundTripAvaje(json, type);
        final JsonNode avajeOutput;

        try {
            avajeOutput = JSON.readTree(output);
        } catch (final IOException details) {
            myParityFailures.add(aPath + " (avaje output is not JSON: " + output + CLOSE_PAREN);
            return;
        }

        if (!equivalent(aNode, avajeOutput)) {
            myFidelityDifferences.add(aPath);
        }

        try {
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, type)));

            if (!jacksonOutput.equals(avajeOutput)) {
                myParityFailures.add(aPath);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (content: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }

    /**
     * Reads and writes a content resource through the avaje configuration, binding it to the supplied class.
     *
     * @param <T> The content class
     * @param aJson The content resource JSON
     * @param aType The content class
     * @return The avaje output as JSON
     */
    private static <T> String roundTripAvaje(final String aJson, final Class<T> aType) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(aType).toJson(jsonb.type(aType).fromJson(aJson));
    }

    /**
     * Checks whether two trees are equivalent, treating a single value and a one-element array holding it as the same.
     *
     * @param aExpected The original fragment
     * @param aActual The round trip output
     * @return {@code true} if the trees are equivalent
     */
    private static boolean equivalent(final JsonNode aExpected, final JsonNode aActual) {
        if (aExpected.isArray() && aActual.isArray()) {
            if (aExpected.size() != aActual.size()) {
                return false;
            }

            for (int index = 0; index < aExpected.size(); index++) {
                if (!equivalent(aExpected.get(index), aActual.get(index))) {
                    return false;
                }
            }

            return true;
        }

        if (aExpected.isArray() && aExpected.size() == 1) {
            return equivalent(aExpected.get(0), aActual);
        }

        if (aActual.isArray() && aActual.size() == 1) {
            return equivalent(aExpected, aActual.get(0));
        }

        if (aExpected.isObject() && aActual.isObject()) {
            if (aExpected.size() != aActual.size()) {
                return false;
            }

            final Iterator<Map.Entry<String, JsonNode>> fields = aExpected.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();
                final JsonNode other = aActual.get(field.getKey());

                if (other == null || !equivalent(field.getValue(), other)) {
                    return false;
                }
            }

            return true;
        }

        return aExpected.equals(aActual);
    }
}
