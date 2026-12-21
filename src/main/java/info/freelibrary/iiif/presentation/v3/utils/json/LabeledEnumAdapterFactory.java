package info.freelibrary.iiif.presentation.v3.utils.json;

import java.lang.reflect.Type;

import info.freelibrary.util.Labeled;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonDataException;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.AdapterFactory;
import io.avaje.jsonb.Jsonb;

/**
 * Creates adapters for enums with IIIF labels (behaviors, profiles, time modes, viewing directions, image formats and
 * qualities, and purposes), so they're written as their label rather than avaje's default, the constant's name. The
 * resource adapters already write these labels; this covers the values on their own.
 */
final class LabeledEnumAdapterFactory implements AdapterFactory {

    @Override
    public JsonAdapter<?> create(final Type aType, final Jsonb aJsonb) {
        if (aType instanceof final Class<?> type && type.isEnum() && Labeled.class.isAssignableFrom(type)) {
            return new LabeledEnumAdapter(type);
        }

        return null;
    }

    /**
     * An adapter that writes an enum constant as its label and reads it back from that label, ignoring case as the
     * enums' own {@code fromLabel} methods do.
     */
    private static final class LabeledEnumAdapter implements JsonAdapter<Object> {

        /** The enum's class. */
        private final Class<?> myType;

        /**
         * Creates an adapter for a labeled enum.
         *
         * @param aType The enum's class
         */
        private LabeledEnumAdapter(final Class<?> aType) {
            myType = aType;
        }

        @Override
        public Object fromJson(final JsonReader aReader) {
            // Read through a tree, which positions a reader that's at the start of the input
            final String label = JsonTrees.read(aReader).asText();

            for (final Object constant : myType.getEnumConstants()) {
                if (((Labeled) constant).label().equalsIgnoreCase(label)) {
                    return constant;
                }
            }

            throw new JsonDataException("Unknown " + myType.getSimpleName() + " label: " + label);
        }

        @Override
        public void toJson(final JsonWriter aWriter, final Object aValue) {
            aWriter.value(((Labeled) aValue).label());
        }
    }
}
