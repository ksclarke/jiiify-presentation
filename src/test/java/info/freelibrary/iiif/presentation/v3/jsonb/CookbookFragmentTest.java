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

import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import org.junit.Test;

/**
 * Checks avaje adapter round trips against Jackson for cookbook target and partOf fragments.
 */
public class CookbookFragmentTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** Jackson parity failures across fixture fragments. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Fidelity differences from the original fixture, retained as diagnostic output. */
    private final List<String> myFidelityDifferences = new ArrayList<>();

    /** Fragments that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /**
     * Checks all cookbook target and partOf fragments.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookFragments() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                final JsonNode root = JSON.readTree(Files.readString(path));
                inspect(root, path.toString());
            }
        }

        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myFidelityDifferences.isEmpty()) {
            System.err.println("Cookbook fragment fidelity differences: " + myFidelityDifferences);
        }

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook fragments unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Recursively finds target and partOf values.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a fragment cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();
                final String fieldPath = aPath + SLASH + field.getKey();

                if ("target".equals(field.getKey())) {
                    inspectTargets(field.getValue(), fieldPath);
                } else if ("partOf".equals(field.getKey())) {
                    inspectPartOfs(field.getValue(), fieldPath);
                }

                inspect(field.getValue(), fieldPath);
            }
        } else if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                inspect(aNode.get(index), aPath + SLASH + index);
            }
        }
    }

    /**
     * Round-trips targets, splitting target arrays into individual target values.
     *
     * @param aNode A target node
     * @param aPath Its JSON path
     * @throws IOException If a fragment cannot be converted to JSON
     */
    private void inspectTargets(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                compareTarget(aNode.get(index), aPath + SLASH + index);
            }
        } else {
            compareTarget(aNode, aPath);
        }
    }

    /**
     * Round-trips partOf values, splitting arrays into individual values.
     *
     * @param aNode A partOf node
     * @param aPath Its JSON path
     * @throws IOException If a fragment cannot be converted to JSON
     */
    private void inspectPartOfs(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                comparePartOf(aNode.get(index), aPath + SLASH + index);
            }
        } else {
            comparePartOf(aNode, aPath);
        }
    }

    /**
     * Compares an avaje target round trip with Jackson and the original fragment.
     *
     * @param aNode A target fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareTarget(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final String output = IIIFJsonb.standard().type(Target.class)
                .toJson(IIIFJsonb.standard().type(Target.class).fromJson(json));

        compareOriginal(aNode, JSON.readTree(output), aPath);

        try {
            final Target jacksonTarget = JSON.readValue(json, Target.class);
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(jacksonTarget));

            if (!jacksonOutput.equals(JSON.readTree(output))) {
                myParityFailures.add(aPath);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (target: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }

    /**
     * Compares an avaje partOf round trip with Jackson and the original fragment.
     *
     * @param aNode A partOf fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void comparePartOf(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final String output = IIIFJsonb.standard().type(PartOf.class)
                .toJson(IIIFJsonb.standard().type(PartOf.class).fromJson(json));

        compareOriginal(aNode, JSON.readTree(output), aPath);

        try {
            final PartOf jacksonPartOf = JSON.readValue(json, PartOf.class);
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(jacksonPartOf));

            if (!jacksonOutput.equals(JSON.readTree(output))) {
                myParityFailures.add(aPath);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (partOf: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }

    /**
     * Retains fidelity differences for the test report.
     *
     * @param aOriginal The original fixture fragment
     * @param aRoundTrip The converted fragment
     * @param aPath The fragment's JSON path
     */
    private void compareOriginal(final JsonNode aOriginal, final JsonNode aRoundTrip, final String aPath) {
        if (!JsonEquivalence.equivalent(aOriginal, aRoundTrip)) {
            myFidelityDifferences.add(aPath);
        }
    }
}
