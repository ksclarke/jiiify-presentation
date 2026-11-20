package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.jsonb.Jsonb;

/**
 * Checks avaje collection round trips against Jackson for every root collection in the cookbook fixtures.
 */
public class CookbookCollectionTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON key that holds the resource type. */
    private static final String TYPE = "type";

    /** The type value of a collection. */
    private static final String COLLECTION = "Collection";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /**
     * The number of fixtures whose root object is a collection. Collections nested inside other fixtures are not
     * counted, so an empty sweep cannot pass silently.
     */
    private static final int COLLECTION_COUNT = 5;

    /** Parity failures between the avaje and Jackson output. */
    private final List<String> myParityFailures = new ArrayList<>();

    /** Collections that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /**
     * Checks every root collection in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookCollections() throws IOException {
        int compared = 0;

        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                final JsonNode root = JSON.readTree(Files.readString(path));

                if (COLLECTION.equals(root.path(TYPE).asText())) {
                    compareCollection(root, path.toString());
                    compared++;
                }
            }
        }

        assertEquals(COLLECTION_COUNT, compared);
        assertEquals(myParityFailures.toString(), 0, myParityFailures.size());

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook collections unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Compares an avaje collection round trip with Jackson.
     *
     * @param aNode A collection fixture
     * @param aPath Its fixture path
     * @throws IOException If the fixture cannot be converted to JSON
     */
    private void compareCollection(final JsonNode aNode, final String aPath) throws IOException {
        final String json = aNode.toString();
        final JsonNode avajeOutput;

        try {
            avajeOutput = JSON.readTree(roundTripAvaje(json));
        } catch (final RuntimeException details) {
            myParityFailures.add(aPath + " (avaje: " + details.getClass().getSimpleName() + ": "
                    + details.getMessage() + CLOSE_PAREN);
            return;
        }

        try {
            final JsonNode jacksonOutput =
                    JSON.readTree(JSON.writeValueAsString(JSON.readValue(json, Collection.class)));

            if (!withoutGuessedFormats(jacksonOutput).equals(withoutGuessedFormats(avajeOutput))) {
                myParityFailures.add(aPath + " (jackson: " + jacksonOutput + ", avaje: " + avajeOutput
                        + CLOSE_PAREN);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (collection: " + details.getClass().getSimpleName() + CLOSE_PAREN);
        }
    }

    /**
     * Normalises the known deviations from Jackson, so that only real differences fail the sweep. The public
     * constructors guess a media type from the ID, which adds a format to thumbnails and logos. The public
     * {@code NavDate} also normalises a date to UTC, so an offset of {@code +00:00} is written as {@code Z}.
     *
     * @param aNode The collection output
     * @return The output without the known deviations
     */
    private static JsonNode withoutGuessedFormats(final JsonNode aNode) {
        final JsonNode copy = aNode.deepCopy();

        stripFormats(copy.get(JsonKeys.THUMBNAIL));

        if (copy.get(JsonKeys.ITEMS) != null) {
            copy.get(JsonKeys.ITEMS).forEach(item -> {
                stripFormats(item.get(JsonKeys.THUMBNAIL));
                normaliseNavDate(item);
            });
        }

        if (copy.get(JsonKeys.PROVIDER) != null) {
            copy.get(JsonKeys.PROVIDER).forEach(provider -> stripFormats(provider.get(JsonKeys.LOGO)));
        }

        return copy;
    }

    /**
     * Rewrites a navigation date in UTC, as the public {@code NavDate} does, if the item has one.
     *
     * @param aItem A collection item output
     */
    private static void normaliseNavDate(final JsonNode aItem) {
        if (aItem.has(JsonKeys.NAV_DATE)) {
            ((ObjectNode) aItem).put(JsonKeys.NAV_DATE,
                    ZonedDateTime.parse(aItem.get(JsonKeys.NAV_DATE).asText()).withZoneSameInstant(ZoneOffset.UTC)
                            .toInstant().toString());
        }
    }

    /**
     * Removes the format from each image object in a list, if there is a list.
     *
     * @param aImages A list of image objects, which may be {@code null}
     */
    private static void stripFormats(final JsonNode aImages) {
        if (aImages != null) {
            aImages.forEach(image -> ((ObjectNode) image).remove(JsonKeys.FORMAT));
        }
    }

    /**
     * Reads and writes a collection through the avaje configuration.
     *
     * @param aJson The collection JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Collection.class).toJson(jsonb.type(Collection.class).fromJson(aJson));
    }
}
