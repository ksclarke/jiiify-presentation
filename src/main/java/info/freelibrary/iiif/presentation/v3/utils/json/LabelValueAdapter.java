package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.function.BiFunction;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.Value;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * A JSONB adapter for label and value pairs, such as metadata and required statements, built through the public
 * constructors of the pair's class.
 *
 * @param <T> The label and value type
 */
public final class LabelValueAdapter<T extends Metadata> implements JsonAdapter<T> {

    /** The adapter used for labels. */
    private final JsonAdapter<Label> myLabelAdapter;

    /** The adapter used for values. */
    private final JsonAdapter<Value> myValueAdapter;

    /** Creates the pair from its label and value. */
    private final BiFunction<Label, Value, T> myFactory;

    /**
     * Creates a label and value adapter.
     *
     * @param aJsonb The avaje JSON configuration
     * @param aFactory Creates the pair from its label and value
     */
    public LabelValueAdapter(final Jsonb aJsonb, final BiFunction<Label, Value, T> aFactory) {
        myLabelAdapter = aJsonb.adapter(Label.class);
        myValueAdapter = aJsonb.adapter(Value.class);
        myFactory = aFactory;
    }

    @Override
    public T fromJson(final JsonReader aReader) {
        Label label = null;
        Value value = null;

        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        aReader.beginObject();

        while (aReader.hasNextField()) {
            switch (aReader.nextField()) {
                case JsonKeys.LABEL -> label = myLabelAdapter.fromJson(aReader);
                case JsonKeys.VALUE -> value = myValueAdapter.fromJson(aReader);
                default -> aReader.skipValue();
            }
        }

        aReader.endObject();

        if (label == null || value == null) {
            throw new IllegalArgumentException("A label and value pair requires both a label and a value");
        }

        return myFactory.apply(label, value);
    }

    @Override
    public void toJson(final JsonWriter aWriter, final T aPair) {
        if (aPair == null) {
            aWriter.nullValue();
            return;
        }

        aWriter.beginObject();
        aWriter.name(JsonKeys.LABEL);
        myLabelAdapter.toJson(aWriter, aPair.getLabel());
        aWriter.name(JsonKeys.VALUE);
        myValueAdapter.toJson(aWriter, aPair.getValue());
        aWriter.endObject();
    }
}
