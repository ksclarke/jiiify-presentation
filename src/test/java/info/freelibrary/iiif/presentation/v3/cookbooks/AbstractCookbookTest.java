package info.freelibrary.iiif.presentation.v3.cookbooks;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.json.Json;
import info.freelibrary.json.JsonObject;
import info.freelibrary.json.JsonOptions;
import info.freelibrary.json.JsonValue;

/**
 * An abstract class that other tests running the cookbooks as test fixtures can extend.
 */
public abstract class AbstractCookbookTest {

    /**
     * A placeholder ID that can be ignore during a comparison.
     */
    private static final String PLACEHOLDER_ID = "ZEROED_OUT_ID";

    /** The keys whose URL values are replaced by the placeholder ID. */
    private static final List<String> ID_KEYS = List.of(JsonKeys.ID, JsonKeys.SOURCE, JsonKeys.TARGET);

    /** The options for pretty-printed JSON. */
    private static final JsonOptions FORMATTED = new JsonOptions().format(true);

    /**
     * A method to retrieve a test fixture JSON document.
     *
     * @param aFile The file to use as a test fixture
     * @return The string representation of the JSON test fixture
     * @throws IOException If there is trouble reading the test fixture
     */
    protected String getExpected(final File aFile) throws IOException {
        return getExpected(aFile.getName());
    }

    /**
     * A method to retrieve a test fixture JSON document.
     *
     * @param aName The name of the file to use as a test fixture
     * @return The string representation of the JSON test fixture
     * @throws IOException If there is trouble reading the test fixture
     */
    protected abstract String getExpected(String aName) throws IOException;

    /**
     * Since the minter's randomly generated IDs will differ from the ones in the expected JSON file, we normalize IDs.
     *
     * @param aJsonString A JSON string whose IDs should be normalized
     * @return The JSON string with its IDs normalized
     * @throws IOException If there is trouble reading the JSON input
     */
    protected String normalizeIDs(final String aJsonString) throws IOException {
        final JsonValue json = Json.parse(aJsonString);

        forEachObject(json, object -> {
            for (final String key : ID_KEYS) {
                object.get(key).filter(value -> value.isString() && value.asString().startsWith("http"))
                        .ifPresent(value -> object.set(key, PLACEHOLDER_ID));
            }
        });

        return json.toString(FORMATTED);
    }

    /**
     * A convenience method that converts durations from doubles to floats.
     *
     * @param aJsonString A JSON string to be updated
     * @return The JsonString that was fed to this method
     */
    protected String updateDuration(final String aJsonString) {
        final JsonValue json = Json.parse(aJsonString);

        // Set from the float's text, so a whole number keeps its decimal point as the library writes it (e.g. 4.0)
        forEachObject(json, object -> object.get(JsonKeys.DURATION).filter(JsonValue::isNumber).ifPresent(duration -> {
            final float seconds = Float.parseFloat(duration.toString());

            object.set(JsonKeys.DURATION, Json.parse(Float.toString(seconds)));
        }));

        return json.toString(FORMATTED);
    }

    /**
     * Visits every object in a JSON value, including the value itself and those nested in objects and arrays.
     *
     * @param aValue A JSON value
     * @param aVisitor An action to perform on each object
     */
    private static void forEachObject(final JsonValue aValue, final Consumer<JsonObject> aVisitor) {
        if (aValue.isObject()) {
            final JsonObject object = aValue.asObject();

            aVisitor.accept(object);

            for (final String name : object.names()) {
                object.get(name).ifPresent(child -> forEachObject(child, aVisitor));
            }
        } else if (aValue.isArray()) {
            aValue.asArray().forEach(child -> forEachObject(child, aVisitor));
        }
    }

}
