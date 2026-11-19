package info.freelibrary.iiif.presentation.v3.jsonb;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.content.ContentResource;

/**
 * A JSONB adapter for the content resources that have a native binding, such as images, videos and text.
 *
 * @param <T> The content class this adapter binds
 */
public final class ContentResourceAdapter<T extends ContentResource<?>> implements JsonAdapter<T> {

    /** The content class this adapter binds. */
    private final Class<T> myType;

    /**
     * Creates a content resource adapter for one content class.
     *
     * @param aType The content class, which must be supported by the content factory
     */
    public ContentResourceAdapter(final Class<T> aType) {
        myType = aType;
    }

    @Override
    public T fromJson(final JsonReader aReader) {
        final JsonNode node = JacksonBridgeAdapter.readTree(aReader);

        return myType.cast(ContentResources.fromTree(node, myType));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final T aResource) {
        if (aResource == null) {
            aWriter.nullValue();
        } else {
            ContentResources.write(aWriter, aResource);
        }
    }
}
