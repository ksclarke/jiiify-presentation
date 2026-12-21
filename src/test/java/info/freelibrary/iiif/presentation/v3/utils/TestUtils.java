
package info.freelibrary.iiif.presentation.v3.utils;

import static info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector.MEDIA_FRAGMENT_SPECIFICATION_URI;
import static info.freelibrary.iiif.presentation.v3.utils.JsonKeys.BODY;
import static info.freelibrary.iiif.presentation.v3.utils.JsonKeys.CONTEXT;
import static info.freelibrary.iiif.presentation.v3.utils.JsonKeys.LANGUAGE;
import static info.freelibrary.iiif.presentation.v3.utils.JsonKeys.MOTIVATION;
import static java.nio.charset.StandardCharsets.UTF_8;

import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.properties.selectors.FragmentSelector;
import info.freelibrary.iiif.presentation.v3.utils.json.JsonParsingException;
import info.freelibrary.json.Json;
import info.freelibrary.json.JsonObject;
import info.freelibrary.json.JsonOptions;
import info.freelibrary.json.JsonValue;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.StringUtils;
import org.junit.Assert;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Base64;
import java.util.Base64.Encoder;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Utilities for running tests.
 */
public final class TestUtils {

    /** A file into which to write out any error diffs. */
    public static final Path DIFF_LINKS = Path.of("target/fixtures-diffs.html");

    /** The directory path of test fixtures. */
    public static final String TEST_DIR = "src/test/resources/json";

    /** A regex to replace the ID with a placeholder. */
    private static final String REPLACED_ID =
            "\"(https://(?:test\\.ingest\\.)?iiif\\.library\\.ucla\\.edu(?:/iiif/2)?/[^\"]*)\"";

    /** A placeholder ID. */
    private static final String REPLACE_ID = "\"PLACEHOLDER_ID\"";

    /** The JSON properties that are okay to collapse. */
    private static final List<String> COLLAPSIBLES = Arrays.asList(CONTEXT, BODY, MOTIVATION, LANGUAGE);

    /** The options for pretty-printed JSON. */
    private static final JsonOptions FORMATTED = new JsonOptions().format(true);

    /** The logger for the test utilities. */
    private static final Logger LOGGER = LoggerFactory.getLogger(TestUtils.class, MessageCodes.BUNDLE);

    /**
     * Creates a new private test utilities class.
     */
    private TestUtils() {
        // This is intentionally left empty.
    }

    /**
     * Swaps out an unpredictable ID pattern with a predictable placeholder.
     *
     * @param aJsonDoc The JSON document containing IDs to replace
     * @return The ID with replacement applied
     */
    public static String replaceIDs(final String aJsonDoc) {
        return aJsonDoc.replaceAll(REPLACED_ID, REPLACE_ID);
    }

    /**
     * Tests equality of two JSON strings.
     *
     * @param aName The name of the test being executed
     * @param anExpectedResult An expected JSON result
     * @param anActualResult An actual JSON result
     * @throws AssertionError If the two JSON strings are not equal
     * @throws RuntimeException If the fixtures' diff file could not be written
     */
    public static void assertEquals(final TestName aName, final String anExpectedResult, final String anActualResult) {
        final JsonOptions config = new JsonOptions().ignoreOrder(true).setCollapsibleArrays(COLLAPSIBLES).format(true);
        final JsonValue expected = Json.parse(anExpectedResult);
        final JsonValue actual = Json.parse(anActualResult);

        addConformsToIfNeeded(expected); // jpv3 adds these by default, when appropriate; the upstream cookbooks don't

        // This double equality check can be problematic, since the first equals() is looser than the assertEquals --
        // `equals` will normalize duration floats, but `assertEquals` will not; so, the wrong error may be displayed
        if (!expected.equals(actual, config)) {
            try {
                Assert.assertEquals(expected.toString(config), actual.toString(config));
            } catch (final AssertionError details) {
                final Encoder encoder = Base64.getEncoder();
                final String diffLink = StringUtils.format(
                        "<p><a href=\"https://jsondiff.com/#left=data:base64,{}&right=data:base64,{}\">{}</a></p>",
                        new String(encoder.encode(expected.toString(config).getBytes()), UTF_8),
                        new String(encoder.encode(actual.toString(config).getBytes()), UTF_8), aName.getMethodName());

                try {
                    // Write a file of HTML links pointing to a better diffs display than what JUnit outputs
                    // We don't append, so this is really only useful when we're running a single test
                    Files.write(DIFF_LINKS, Collections.singletonList(diffLink), StandardOpenOption.CREATE,
                            StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
                } catch (final IOException ioErrDetails) {
                    throw new RuntimeException(ioErrDetails);
                }

                throw new AssertionError(details.getMessage());
            }
        }
    }

    /**
     * A test utility to make working with {@code Optional}s easier.
     *
     * @param <T> A type of value
     * @param aValue A value to test against
     * @param anOptValue A value wrapped in an {@code Optional}
     * @throws AssertionError The error thrown in the test fails
     */
    public static <T> void assertOptEquals(final T aValue, final Optional<T> anOptValue) throws AssertionError {
        if (anOptValue.isEmpty()) {
            throw new AssertionError(LOGGER.getMessage(MessageCodes.JPA_148));
        }

        Assert.assertEquals(aValue, anOptValue.get());
    }

    /**
     * A convenience method that pretty prints a JSON string so that multiple comparison strings will have the same
     * formatting.
     *
     * @param aJsonString A JSON string
     * @return A formatted JSON string
     * @throws JsonParsingException If the format cannot be parsed from the supplied JSON string
     */
    public static String format(final String aJsonString) {
        try {
            return Json.parse(aJsonString).toString(FORMATTED);
        } catch (final RuntimeException details) { // magicfree's parse exception is unchecked
            throw new JsonParsingException(details);
        }
    }

    /**
     * Reads a UTF-8 file, without its final line ending. This matches the freelib-utils {@code StringUtils.read}
     * method that version 7 removed, so the tests compare the same strings they did before.
     *
     * @param aFile A file to read
     * @return The file's contents
     * @throws IOException If the file cannot be read
     */
    public static String read(final File aFile) throws IOException {
        return read(aFile, UTF_8);
    }

    /**
     * Reads a file in the supplied character set, without its final line ending.
     *
     * @param aFile A file to read
     * @param aCharset The file's character set
     * @return The file's contents
     * @throws IOException If the file cannot be read
     */
    public static String read(final File aFile, final Charset aCharset) throws IOException {
        final String contents = Files.readString(aFile.toPath(), aCharset);

        return contents.endsWith("\n") ? contents.substring(0, contents.length() - 1) : contents;
    }

    /**
     * Gets the JSON of a top-level field in a test fixture.
     *
     * @param aFixture A fixture file containing a JSON object
     * @param aKey The name of a field in the object
     * @return The field's JSON
     * @throws IOException If the fixture cannot be read
     * @throws java.util.NoSuchElementException If the fixture doesn't have the field
     */
    public static String fixtureArray(final File aFixture, final String aKey) throws IOException {
        return Json.parse(read(aFixture)).asObject().get(aKey).orElseThrow().toString();
    }

    /**
     * Gets the JSON of one element of a top-level array field in a test fixture.
     *
     * @param aFixture A fixture file containing a JSON object
     * @param aKey The name of an array field in the object
     * @param aIndex The index of the element
     * @return The element's JSON
     * @throws IOException If the fixture cannot be read
     * @throws java.util.NoSuchElementException If the fixture doesn't have the field
     */
    public static String fixtureItem(final File aFixture, final String aKey, final int aIndex) throws IOException {
        return Json.parse(read(aFixture)).asObject().getJsonArray(aKey).orElseThrow().get(aIndex)
                .toString();
    }

    /**
     * Creates an ID suffix.
     *
     * @return An ID suffix
     */
    public static String getRandom() {
        final ThreadLocalRandom random = ThreadLocalRandom.current();
        final StringBuilder buffer = new StringBuilder();

        for (int index = 0; index < 4; index++) {
            buffer.append(random.nextInt(10));
        }

        return buffer.toString();
    }

    /**
     * Returns an object as JSON.
     *
     * @param aObject An object to convert into JSON
     * @return The supplied object's JSON representation
     */
    public static String toJson(final Object aObject) {
        return toJson(null, aObject, false);
    }

    /**
     * Returns an object as JSON.
     *
     * @param aObject An object to convert into JSON
     * @param aList Whether aObject should be interpreted as a list of objects to serialize
     * @return The supplied object's JSON representation
     */
    public static String toJson(final Object aObject, final boolean aList) {
        return toJson(null, aObject, aList);
    }

    /**
     * Returns a named object as JSON.
     *
     * @param aName A name for the supplied object
     * @param aObject An object to convert into JSON
     * @return The supplied object's JSON representation
     */
    public static String toJson(final String aName, final Object aObject) {
        return toJson(aName, aObject, false);
    }

    /**
     * Returns a named object as JSON.
     *
     * @param aName A name for the supplied object
     * @param aObject An object to convert into JSON
     * @param aList Whether aObject should be interpreted as a list of objects to serialize
     * @return The supplied object's JSON representation
     */
    public static String toJson(final String aName, final Object aObject, final boolean aList) {
        final String json;

        if (aList) {
            final StringJoiner joiner = new StringJoiner(",", "[", "]");

            for (final Object object : (List<?>) aObject) {
                joiner.add(IIIFJsonb.standard().toJson(object));
            }

            json = joiner.toString();
        } else {
            json = IIIFJsonb.standard().toJson(aObject);
        }

        return aName != null ? "{\"" + aName + "\" : " + json + "}" : json;
    }
    /**
     * Adds the conformsTo property to a JSON object if it doesn't already exist.
     *
     * @param aJsonValue The JSON to add the conformsTo property to
     */
    private static void addConformsToIfNeeded(final JsonValue aJsonValue) {
        if (!aJsonValue.isObject()) {
            return;
        }

        aJsonValue.asObject().getJsonArray(JsonKeys.ITEMS).ifPresent(items -> items.forEach(TestUtils::processItem));
    }

    /**
     * Processes a JSON item, looking for annotations.
     *
     * @param aItem An item to check for the presence of an annotation
     */
    private static void processItem(final JsonValue aItem) {
        aItem.asObject().getJsonArray(JsonKeys.ANNOTATIONS)
                .ifPresent(annotations -> annotations.forEach(TestUtils::processAnnotation));
    }

    /**
     * Processes an annotation, looking for annotation items.
     *
     * @param aAnnotation An annotation to check for the presence of an annotation item
     */
    private static void processAnnotation(final JsonValue aAnnotation) {
        aAnnotation.asObject().getJsonArray(JsonKeys.ITEMS)
                .ifPresent(items -> items.forEach(TestUtils::processAnnotationItem));
    }

    /**
     * Processes an annotation item, looking for a fragment selector.
     *
     * @param aAnnotationItem An annotation item to check for the presence of a fragment selector
     */
    private static void processAnnotationItem(final JsonValue aAnnotationItem) {
        if (!aAnnotationItem.isObject()) {
            return;
        }

        aAnnotationItem.asObject().get(JsonKeys.TARGET).filter(JsonValue::isObject).map(JsonValue::asObject)
                .flatMap(target -> target.getJsonObject(JsonKeys.SELECTOR)).filter(TestUtils::isFragmentSelector)
                .ifPresent(selector -> selector.set(JsonKeys.CONFORMS_TO, MEDIA_FRAGMENT_SPECIFICATION_URI.toString()));
    }

    /**
     * Checks if a selector is a fragment selector.
     *
     * @param aSelector A selector to check
     * @return True if the selector is a fragment selector, false otherwise
     */
    private static boolean isFragmentSelector(final JsonObject aSelector) {
        return aSelector.getString(JsonKeys.TYPE).filter(FragmentSelector.class.getSimpleName()::equals).isPresent();
    }
}
