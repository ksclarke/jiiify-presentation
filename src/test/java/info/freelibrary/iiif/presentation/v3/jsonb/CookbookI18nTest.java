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

import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.RequiredStatement;
import info.freelibrary.iiif.presentation.v3.properties.Summary;
import info.freelibrary.iiif.presentation.v3.properties.Value;
import info.freelibrary.iiif.presentation.v3.jsonb.TestJson;

import org.junit.Test;

/**
 * Checks avaje internationalized property round trips for every label, summary, value, metadata and required statement
 * in the cookbook.
 */
public class CookbookI18nTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON path separator. */
    private static final String SLASH = "/";

    /** The label key. */
    private static final String LABEL = "label";

    /** The summary key. */
    private static final String SUMMARY = "summary";

    /** The value key. */
    private static final String VALUE = "value";

    /** The metadata key. */
    private static final String METADATA = "metadata";

    /** The required statement key. */
    private static final String REQUIRED_STATEMENT = "requiredStatement";

    /** Failures in the avaje output. */
    private final List<String> myFailures = new ArrayList<>();

    /**
     * Checks every internationalized property in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookI18nProperties() throws IOException {
        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                inspect(TestJson.readTree(Files.readString(path)), path.toString());
            }
        }

        assertEquals(myFailures.toString(), 0, myFailures.size());
    }

    /**
     * Recursively finds every label, summary, value, metadata and required statement.
     *
     * @param aNode The current JSON node
     * @param aPath The current fixture path
     * @throws IOException If a property cannot be converted to JSON
     */
    private void inspect(final JsonNode aNode, final String aPath) throws IOException {
        if (aNode.isObject()) {
            final Iterator<Map.Entry<String, JsonNode>> fields = aNode.fields();

            while (fields.hasNext()) {
                final Map.Entry<String, JsonNode> field = fields.next();
                final String key = field.getKey();
                final String path = aPath + SLASH + key;

                if (LABEL.equals(key) || SUMMARY.equals(key) || VALUE.equals(key)) {
                    compareI18n(key, field.getValue(), path);
                } else if (METADATA.equals(key) || REQUIRED_STATEMENT.equals(key)) {
                    compareLabelValues(key, field.getValue(), path);
                }

                inspect(field.getValue(), path);
            }
        } else if (aNode.isArray()) {
            for (int index = 0; index < aNode.size(); index++) {
                inspect(aNode.get(index), aPath + SLASH + index);
            }
        }
    }

    /**
     * Compares one label, summary or value round trip with the original.
     *
     * @param aKey The property key
     * @param aNode The property fragment
     * @param aPath Its JSON path
     * @throws IOException If the fragment cannot be converted to JSON
     */
    private void compareI18n(final String aKey, final JsonNode aNode, final String aPath) throws IOException {
        if (!aNode.isObject()) {
            return;
        }

        final String json = aNode.toString();
        final JsonNode avajeOutput;

        if (LABEL.equals(aKey)) {
            avajeOutput = roundTripAvaje(Label.class, json);
        } else if (SUMMARY.equals(aKey)) {
            avajeOutput = roundTripAvaje(Summary.class, json);
        } else {
            avajeOutput = roundTripAvaje(Value.class, json);
        }

        if (!JsonEquivalence.equivalent(aNode, avajeOutput)) {
            myFailures.add(aPath);
        }
    }

    /**
     * Compares each metadata or required statement round trip with the original.
     *
     * @param aKey The property key
     * @param aNode The array or object holding the label and value pairs
     * @param aPath Its JSON path
     * @throws IOException If a fragment cannot be converted to JSON
     */
    private void compareLabelValues(final String aKey, final JsonNode aNode, final String aPath) throws IOException {
        final List<JsonNode> entries = aNode.isArray() ? toList(aNode) : List.of(aNode);

        for (int index = 0; index < entries.size(); index++) {
            final JsonNode entry = entries.get(index);

            if (!entry.isObject() || !entry.has(LABEL) || !entry.has(VALUE)) {
                continue;
            }

            final String json = entry.toString();
            final JsonNode avajeOutput;

            if (METADATA.equals(aKey)) {
                avajeOutput = roundTripAvaje(Metadata.class, json);
            } else {
                avajeOutput = roundTripAvaje(RequiredStatement.class, json);
            }

            if (!JsonEquivalence.equivalent(entry, avajeOutput)) {
                myFailures.add(aPath + SLASH + index);
            }
        }
    }

    /**
     * Reads a property with avaje and writes it back as a Jackson tree.
     *
     * @param <T> A property type
     * @param aType The property class
     * @param aJson A property fragment
     * @return The avaje round trip as a tree
     * @throws IOException If the output cannot be parsed as JSON
     */
    private static <T> JsonNode roundTripAvaje(final Class<T> aType, final String aJson) throws IOException {
        final T value = IIIFJsonb.standard().type(aType).fromJson(aJson);

        return TestJson.readTree(IIIFJsonb.standard().type(aType).toJson(value));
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
