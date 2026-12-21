package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.List;
import java.util.function.Function;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.properties.I18n;

/**
 * A JSONB adapter for internationalized properties such as labels, summaries and values, built through their public
 * constructors and getters.
 *
 * @param <T> The internationalized property type
 */
public final class I18nAdapter<T> implements JsonAdapter<T> {

    /** Creates a property from its internationalizations. */
    private final Function<List<I18n>, T> myFactory;

    /** Gets the internationalizations of a property. */
    private final Function<T, List<I18n>> myAccessor;

    /**
     * Creates an internationalized property adapter.
     *
     * @param aFactory Creates a property from its internationalizations
     * @param aAccessor Gets the internationalizations of a property
     */
    public I18nAdapter(final Function<List<I18n>, T> aFactory, final Function<T, List<I18n>> aAccessor) {
        myFactory = aFactory;
        myAccessor = aAccessor;
    }

    @Override
    public T fromJson(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        return myFactory.apply(I18nCodec.read(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final T aProperty) {
        if (aProperty == null) {
            aWriter.nullValue();
        } else {
            I18nCodec.write(aWriter, myAccessor.apply(aProperty));
        }
    }
}
