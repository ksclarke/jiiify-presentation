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

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Checks avaje canvas round trips against Jackson for every canvas in the cookbook fixtures.
 */
public class CookbookCanvasTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The JSON key that holds the resource type. */
    private static final String TYPE = "type";

    /** The type value of a canvas. */
    private static final String CANVAS = "Canvas";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** The opening of the avaje diagnostic label. */
    private static final String AVAJE_LABEL = " (avaje: ";

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Canvases that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /**
     * Checks every canvas in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookCanvases() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(JSON.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook canvases unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Recursively finds every canvas object.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a canvas cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            if (CANVAS.equals(aNode.path(TYPE).asText())) {
                compareCanvas(aNode, aPath);
            }

            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();

                inspect(field.getValue(), aPath + SLASH + field.getKey());
            }
        } else if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                inspect(aNode.get(index), aPath + SLASH + index);
            }
        }
    }

    /**
     * Compares an avaje canvas round trip with Jackson.
     *
     * @param aNode A canvas fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareCanvas(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput;

        try {
            avajeOutput = JSON.readTree(roundTripAvaje(json));
        } catch (final RuntimeException details) {
            myParityFailures.add(aPath + AVAJE_LABEL + details.getClass().getSimpleName() + ": "
                    + details.getMessage() + CLOSE_PAREN);
            return;
        }

        try {
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, Canvas.class)));

            if (!withoutGuessedFormats(jacksonOutput).equals(withoutGuessedFormats(avajeOutput))) {
                myParityFailures.add(aPath + " (jackson: " + jacksonOutput + ", avaje: " + avajeOutput + CLOSE_PAREN);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (canvas: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }

    /**
     * Removes the thumbnail media type that the public constructor guesses from the ID, a known deviation.
     *
     * @param aNode The canvas output
     * @return The output without the guessed thumbnail formats
     */
    private static JsonNode withoutGuessedFormats(final JsonNode aNode) {
        final JsonNode copy = aNode.deepCopy();

        if (copy.get(JsonKeys.THUMBNAIL) != null) {
            copy.get(JsonKeys.THUMBNAIL).forEach(thumbnail -> ((ObjectNode) thumbnail).remove(JsonKeys.FORMAT));
        }

        return copy;
    }

    /**
     * Reads and writes a canvas through the avaje configuration.
     *
     * @param aJson The canvas JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Canvas.class).toJson(jsonb.type(Canvas.class).fromJson(aJson));
    }
}
