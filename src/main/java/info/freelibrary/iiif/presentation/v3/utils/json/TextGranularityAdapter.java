package info.freelibrary.iiif.presentation.v3.utils.json;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.properties.TextGranularity;

/**
 * A JSONB adapter for text granularity, which is written as its label string.
 */
public final class TextGranularityAdapter implements JsonAdapter<TextGranularity> {

    @Override
    public TextGranularity fromJson(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        return new TextGranularity(aReader.readString());
    }

    @Override
    public void toJson(final JsonWriter aWriter, final TextGranularity aTextGranularity) {
        if (aTextGranularity == null) {
            aWriter.nullValue();
        } else {
            aWriter.value(aTextGranularity.label());
        }
    }
}
