package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.exts.geo.Geometry;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.AdapterFactory;
import io.avaje.jsonb.Jsonb;

import java.lang.reflect.Type;
import java.util.List;

/**
 * Supplies adapters for concrete classes whose JSON is handled by an adapter registered for a supertype. avaje looks
 * adapters up by exact type, so without this factory, serializing a {@code ContentStateAnnotation} (or calling
 * {@code type(SpecificResource.class)}) fails even though the {@link Annotation} and {@link Target} adapters can
 * handle those classes.
 */
final class SubtypeAdapterFactory implements AdapterFactory {

    /** The supertypes whose subclasses are read and written with the supertype's adapter. */
    private static final List<Class<?>> SUPERTYPES =
            List.of(Annotation.class, Service.class, Selector.class, Geometry.class);

    /**
     * Creates an adapter for annotation, service, selector and geometry subclasses and specific resources, delegating
     * to their supertype adapters.
     *
     * @param aType The requested type
     * @param aJsonb The Jsonb instance that supplies the delegate adapters
     * @return An adapter, or {@code null} if this factory doesn't handle the type
     */
    @Override
    public JsonAdapter<?> create(final Type aType, final Jsonb aJsonb) {
        if (!(aType instanceof final Class<?> type)) {
            return null;
        }

        // Each supertype has its own registration; this covers its subclasses, and keeps the factory from looking a
        // supertype up through itself
        for (final Class<?> supertype : SUPERTYPES) {
            if (type != supertype && supertype.isAssignableFrom(type)) {
                return new SubtypeAdapter<>(type, aJsonb.adapter(supertype));
            }
        }

        // Only SpecificResource is matched by name; other Target subclasses (e.g. Canvas) have their own adapters
        if (type == SpecificResource.class) {
            return new SubtypeAdapter<>(type, aJsonb.adapter(Target.class));
        }

        return null;
    }

    /**
     * An adapter that delegates to a supertype's adapter and checks that values it reads are of the requested class.
     *
     * @param <T> The supertype handled by the delegate adapter
     */
    private static final class SubtypeAdapter<T> implements JsonAdapter<T> {

        /** The requested class. */
        private final Class<?> myType;

        /** The supertype's adapter. */
        private final JsonAdapter<T> myDelegate;

        /**
         * Creates a subtype adapter.
         *
         * @param aType The requested class
         * @param aDelegate The supertype's adapter
         */
        private SubtypeAdapter(final Class<?> aType, final JsonAdapter<T> aDelegate) {
            myType = aType;
            myDelegate = aDelegate;
        }

        /**
         * Writes the value with the supertype's adapter.
         *
         * @param aWriter The JSON writer
         * @param aValue The value
         */
        @Override
        public void toJson(final JsonWriter aWriter, final T aValue) {
            myDelegate.toJson(aWriter, aValue);
        }

        /**
         * Reads a value with the supertype's adapter.
         *
         * @param aReader The JSON reader
         * @return The value
         * @throws IllegalArgumentException If the JSON describes a different class than the one requested
         */
        @Override
        public T fromJson(final JsonReader aReader) {
            final T value = myDelegate.fromJson(aReader);

            if (value != null && !myType.isInstance(value)) {
                throw new IllegalArgumentException("Expected " + myType.getSimpleName() + " but JSON describes " +
                        value.getClass().getSimpleName());
            }

            return value;
        }
    }
}
