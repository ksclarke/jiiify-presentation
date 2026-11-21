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

import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.jsonb.TestJson;

import org.junit.Test;

/**
 * Checks avaje annotation page round trips for every annotation page in the cookbook fixtures.
 */
public class CookbookAnnotationPageTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The JSON key that holds the annotation page type. */
    private static final String TYPE = "type";

    /** The type value of an annotation page. */
    private static final String ANNOTATION_PAGE = "AnnotationPage";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** The opening of the avaje diagnostic label. */
    private static final String AVAJE_LABEL = " (avaje: ";

    /** Failures in the avaje output. */
    private final List<String> myFailures = new ArrayList<>();

    /**
     * Checks every annotation page in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookAnnotationPages() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(TestJson.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myFailures.toString(), 0, myFailures.size());
    }

    /**
     * Recursively finds every annotation page object.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a page cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            if (ANNOTATION_PAGE.equals(aNode.path(TYPE).asText())) {
                comparePage(aNode, aPath);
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
     * Compares an avaje annotation page round trip with the original fragment.
     *
     * @param aNode An annotation page fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void comparePage(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput;

        try {
            avajeOutput = TestJson.readTree(roundTripAvaje(json));
        } catch (final RuntimeException details) {
            myFailures.add(aPath + AVAJE_LABEL + details.getClass().getSimpleName() + ": "
                    + details.getMessage() + CLOSE_PAREN);
            return;
        }

        if (!JsonEquivalence.equivalent(aNode, avajeOutput)) {
            myFailures.add(aPath + AVAJE_LABEL + avajeOutput + CLOSE_PAREN);
        }
    }

    /**
     * Reads and writes an annotation page through the avaje configuration.
     *
     * @param aJson The annotation page JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(AnnotationPage.class).toJson(jsonb.type(AnnotationPage.class).fromJson(aJson));
    }
}
