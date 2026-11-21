package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Checks avaje annotation round trips against Jackson for every annotation in the cookbook fixtures.
 */
public class CookbookAnnotationTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The JSON key that holds an object's type. */
    private static final String TYPE = "type";

    /** The type value that marks an annotation. */
    private static final String ANNOTATION = "Annotation";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Fidelity differences from the original fixture, retained as diagnostic output. */
    private final List<String> myFidelityDifferences = new ArrayList<>();

    /** Annotations that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /**
     * Checks every annotation in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookAnnotations() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(JSON.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myFidelityDifferences.isEmpty()) {
            System.err.println("Cookbook annotation fidelity differences: " + myFidelityDifferences);
        }

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook annotations unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Recursively finds every annotation object.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If an annotation cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            final JsonNode type = aNode.get(TYPE);

            if (type != null && ANNOTATION.equals(type.asText())) {
                compareAnnotation(aNode, aPath);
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
     * Compares an avaje annotation round trip with Jackson and the original fragment.
     *
     * @param aNode An annotation fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareAnnotation(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final String output = IIIFJsonb.standard().type(Annotation.class)
                .toJson(IIIFJsonb.standard().type(Annotation.class).fromJson(json));
        final JsonNode avajeOutput;

        try {
            avajeOutput = JSON.readTree(output);
        } catch (final IOException details) {
            myParityFailures.add(aPath + " (avaje output is not JSON: " + output + CLOSE_PAREN);
            return;
        }

        if (!JsonEquivalence.equivalent(aNode, avajeOutput)) {
            myFidelityDifferences.add(aPath);
        }

        try {
            final Annotation<?> jacksonAnnotation = JSON.readValue(json, Annotation.class);
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(jacksonAnnotation));

            if (!jacksonOutput.equals(avajeOutput)) {
                myParityFailures.add(aPath);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (annotation: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }
}
