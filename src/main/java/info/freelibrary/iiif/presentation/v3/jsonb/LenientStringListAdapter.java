package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * A JSONB adapter for string lists that also accepts a single string, as Jackson's
 * {@code ACCEPT_SINGLE_VALUE_AS_ARRAY} feature does.
 */
public final class LenientStringListAdapter implements JsonAdapter<List<String>> {

    /**
     * Creates a lenient string list adapter.
     *
     * @param aJsonb An avaje JSON builder
     */
    public LenientStringListAdapter(final Jsonb aJsonb) {
        // Nothing to configure; the adapter only reads and writes strings
    }

    @Override
    public List<String> fromJson(final JsonReader aReader) {
        final List<String> values = new ArrayList<>();

        if (aReader.currentToken() == JsonReader.Token.BEGIN_ARRAY) {
            aReader.beginArray();

            while (aReader.hasNextElement()) {
                values.add(aReader.readString());
            }

            aReader.endArray();
        } else {
            values.add(aReader.readString());
        }

        return values;
    }

    @Override
    public void toJson(final JsonWriter aWriter, final List<String> aValue) {
        if (aValue == null) {
            aWriter.nullValue();
        } else {
            aWriter.beginArray();

            for (final String value : aValue) {
                aWriter.value(value);
            }

            aWriter.endArray();
        }
    }
}
