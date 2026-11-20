package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.jsonb.Jsonb;

/**
 * Checks avaje round trips against Jackson for every root document in the cookbook fixtures, across all root types.
 */
public class CookbookRoundTripTest {

    /** The root directory containing cookbook fixture JSON. */
    private static final Path COOKBOOK_PATH = Path.of("src/test/resources/cookbook");

    /** The JSON key that holds the resource type. */
    private static final String TYPE = "type";

    /** The JSON key for a navigation date. */
    private static final String NAV_DATE = "navDate";

    /** The closing parenthesis used in diagnostic messages. */
    private static final String CLOSE_PAREN = ")";

    /** The separator between a label and its value in diagnostic messages. */
    private static final String SEPARATOR = ": ";

    /** The IIIF type of a manifest. */
    private static final String MANIFEST = "Manifest";

    /** The IIIF type of a collection. */
    private static final String COLLECTION = "Collection";

    /** The IIIF type of an annotation page. */
    private static final String ANNOTATION_PAGE = "AnnotationPage";

    /** The IIIF type of an annotation. */
    private static final String ANNOTATION = "Annotation";

    /** The one fixture whose root ID has a trailing space, which the public ID check rejects. */
    private static final String TRAILING_SPACE_ID = "0229-behavior-ranges/manifest.json";

    /** The root resource classes, keyed by their IIIF type. */
    private static final Map<String, Class<?>> ROOT_TYPES = Map.of(MANIFEST, Manifest.class, COLLECTION,
            Collection.class, ANNOTATION_PAGE, AnnotationPage.class, ANNOTATION, Annotation.class);

    /**
     * The number of root fixtures of each type. Documents nested inside other fixtures are not counted, so an empty
     * sweep cannot pass silently.
     */
    private static final Map<String, Integer> EXPECTED_COUNTS = Map.of(MANIFEST, 78, COLLECTION, 5, ANNOTATION_PAGE,
            8, ANNOTATION, 2);

    /** Parity failures between the avaje and Jackson output, and unexpected root types. */
    private final List<String> myFailures = new ArrayList<>();

    /** Documents that Jackson cannot bind, retained as diagnostic output. */
    private final List<String> myJacksonGaps = new ArrayList<>();

    /** Known deviations where avaje rejects an input that Jackson accepts, retained as diagnostic output. */
    private final List<String> myKnownDeviations = new ArrayList<>();

    /**
     * Checks every root document in the cookbook fixtures.
     *
     * @throws IOException If a cookbook fixture cannot be read
     */
    @Test
    public void testCookbookRoundTrips() throws IOException {
        final Map<String, Integer> compared = new HashMap<>();

        try (Stream<Path> paths = Files.walk(COOKBOOK_PATH)) {
            for (final Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                final JsonNode root = JSON.readTree(Files.readString(path));
                final String type = root.path(TYPE).asText();

                if (ROOT_TYPES.containsKey(type)) {
                    compare(ROOT_TYPES.get(type), root.toString(), path.toString());
                    compared.merge(type, 1, Integer::sum);
                } else if (root.has(TYPE)) {
                    myFailures.add(path + " (unexpected root type: " + type + CLOSE_PAREN);
                }
            }
        }

        assertEquals(EXPECTED_COUNTS, compared);
        assertEquals(myFailures.toString(), 0, myFailures.size());

        if (!myKnownDeviations.isEmpty()) {
            System.err.println("Known avaje deviations from Jackson: " + myKnownDeviations);
        }

        if (!myJacksonGaps.isEmpty()) {
            System.err.println("Cookbook documents unsupported by the Jackson baseline: " + myJacksonGaps);
        }
    }

    /**
     * Compares an avaje round trip of a root document with Jackson.
     *
     * @param <T> The root resource type
     * @param aType The root resource class
     * @param aJson The document JSON
     * @param aPath Its fixture path
     * @throws IOException If the output cannot be converted to JSON
     */
    private <T> void compare(final Class<T> aType, final String aJson, final String aPath) throws IOException {
        final JsonNode avajeOutput;

        try {
            avajeOutput = JSON.readTree(avajeRoundTrip(aType, aJson));
        } catch (final RuntimeException details) {
            if (aPath.endsWith(TRAILING_SPACE_ID)) {
                myKnownDeviations.add(aPath + " (avaje: ID check rejects a trailing space" + CLOSE_PAREN);
            } else {
                myFailures.add(aPath + " (avaje: " + details.getClass().getSimpleName() + SEPARATOR
                        + details.getMessage() + CLOSE_PAREN);
            }

            return;
        }

        try {
            final JsonNode jacksonOutput = JSON.readTree(JSON.writeValueAsString(JSON.readValue(aJson, aType)));

            if (!normalise(jacksonOutput).equals(normalise(avajeOutput))) {
                myFailures.add(aPath + " (jackson: " + jacksonOutput + ", avaje: " + avajeOutput + CLOSE_PAREN);
            }
        } catch (final RuntimeException details) {
            myJacksonGaps.add(aPath + " (" + aType.getSimpleName() + SEPARATOR + details.getClass().getSimpleName()
                    + CLOSE_PAREN);
        }
    }

    /**
     * Returns a copy of a tree with the known deviations from Jackson removed, so that only real differences fail the
     * sweep. The public constructors guess a media type from the ID, which adds a format to thumbnails and logos. The
     * public {@code NavDate} also normalises a date to UTC, so an offset of {@code +00:00} is written as {@code Z}.
     *
     * @param aNode The round trip output
     * @return The output without the known deviations
     */
    private static JsonNode normalise(final JsonNode aNode) {
        final JsonNode copy = aNode.deepCopy();

        normaliseNode(copy);

        return copy;
    }

    /**
     * Normalises a node and, recursively, all of its children.
     *
     * @param aNode A node of a round trip output
     */
    private static void normaliseNode(final JsonNode aNode) {
        if (aNode.isArray()) {
            aNode.forEach(CookbookRoundTripTest::normaliseNode);
        } else if (aNode.isObject()) {
            final ObjectNode object = (ObjectNode) aNode;

            normaliseNavDate(object);
            object.fields().forEachRemaining(entry -> {
                if (JsonKeys.THUMBNAIL.equals(entry.getKey()) || JsonKeys.LOGO.equals(entry.getKey())) {
                    stripFormats(entry.getValue());
                }

                normaliseNode(entry.getValue());
            });
        }
    }

    /**
     * Rewrites a navigation date in UTC, if the object has one that parses as a date.
     *
     * @param aObject A JSON object
     */
    private static void normaliseNavDate(final ObjectNode aObject) {
        final JsonNode navDate = aObject.get(NAV_DATE);

        if (navDate != null && navDate.isTextual()) {
            utcInstant(navDate.asText()).ifPresent(instant -> aObject.put(NAV_DATE, instant));
        }
    }

    /**
     * Converts a date to a UTC instant.
     *
     * @param aDate A date with an offset
     * @return The UTC instant, or an empty value if the text isn't a date
     */
    private static Optional<String> utcInstant(final String aDate) {
        try {
            return Optional.of(ZonedDateTime.parse(aDate).withZoneSameInstant(ZoneOffset.UTC).toInstant().toString());
        } catch (final DateTimeParseException details) {
            return Optional.empty();
        }
    }

    /**
     * Removes the format from a thumbnail or logo, which may be a single object or a list of them.
     *
     * @param aImages The image or images
     */
    private static void stripFormats(final JsonNode aImages) {
        if (aImages.isArray()) {
            aImages.forEach(image -> ((ObjectNode) image).remove(JsonKeys.FORMAT));
        } else if (aImages.isObject()) {
            ((ObjectNode) aImages).remove(JsonKeys.FORMAT);
        }
    }

    /**
     * Reads and writes a root document through the avaje configuration.
     *
     * @param <T> The root resource type
     * @param aType The root resource class
     * @param aJson The document JSON
     * @return The avaje output as JSON
     */
    private static <T> String avajeRoundTrip(final Class<T> aType, final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(aType).toJson(jsonb.type(aType).fromJson(aJson));
    }
}
