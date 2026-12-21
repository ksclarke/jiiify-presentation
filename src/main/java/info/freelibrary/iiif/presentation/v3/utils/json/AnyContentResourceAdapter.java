package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.util.warnings.JDK;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * An adapter for the {@link ContentResource} interface, for reading a content resource whose class isn't known in
 * advance. It reads the resource as the class its {@code type} names, and writes it with its own class's adapter.
 */
final class AnyContentResourceAdapter implements JsonAdapter<ContentResource<?>> {

    /** The avaje configuration whose adapters are used for the concrete classes. */
    private final Jsonb myJsonb;

    /**
     * Creates an adapter for content resources of any type.
     *
     * @param aJsonb The avaje configuration whose adapters are used for the concrete classes
     */
    AnyContentResourceAdapter(final Jsonb aJsonb) {
        myJsonb = aJsonb;
    }

    /**
     * Reads a content resource as the class its {@code type} names.
     *
     * @throws IllegalArgumentException If the resource's type isn't one the library models
     */
    @Override
    public ContentResource<?> fromJson(final JsonReader aReader) {
        return AnnotationBodies.readKnown(myJsonb, JsonTrees.read(aReader));
    }

    @Override
    @SuppressWarnings({ JDK.UNCHECKED, JDK.RAW_TYPES })
    public void toJson(final JsonWriter aWriter, final ContentResource<?> aResource) {
        if (aResource == null) {
            aWriter.nullValue();
        } else {
            ((JsonAdapter) myJsonb.adapter(aResource.getClass())).toJson(aWriter, aResource);
        }
    }
}
