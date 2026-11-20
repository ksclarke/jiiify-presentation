package info.freelibrary.iiif.presentation.v3.jsonb;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.DatasetContent;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.ModelContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;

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

    /**
     * Registers an adapter for each content class that has a native binding.
     *
     * @param aBuilder The builder to add the adapters to
     * @return The builder
     */
    static Jsonb.Builder register(final Jsonb.Builder aBuilder) {
        return aBuilder.add(ImageContent.class, jsonb -> new ContentResourceAdapter<>(ImageContent.class))
                .add(VideoContent.class, jsonb -> new ContentResourceAdapter<>(VideoContent.class))
                .add(SoundContent.class, jsonb -> new ContentResourceAdapter<>(SoundContent.class))
                .add(TextContent.class, jsonb -> new ContentResourceAdapter<>(TextContent.class))
                .add(DatasetContent.class, jsonb -> new ContentResourceAdapter<>(DatasetContent.class))
                .add(ModelContent.class, jsonb -> new ContentResourceAdapter<>(ModelContent.class));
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
