package info.freelibrary.iiif.presentation.v3.utils.json;


import info.freelibrary.iiif.presentation.v3.content.CanvasContent;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.DatasetContent;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.ModelContent;
import info.freelibrary.iiif.presentation.v3.content.OtherContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.TextualBody;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * A JSONB adapter for the content resources that have a native binding, such as images, videos and text.
 *
 * @param <T> The content class this adapter binds
 */
public final class ContentResourceAdapter<T extends ContentResource<?>> implements JsonAdapter<T> {

    /** The content class this adapter binds. */
    private final Class<T> myType;

    /** The JSON builder that created this adapter, carrying the reference-link setting. */
    private final Jsonb myJsonb;

    /**
     * Creates a content resource adapter for one content class.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aType The content class, which must be supported by the content factory
     */
    public ContentResourceAdapter(final Jsonb aJsonb, final Class<T> aType) {
        myJsonb = aJsonb;
        myType = aType;
    }

    /**
     * Registers an adapter for each content class that has a native binding.
     *
     * @param aBuilder The builder to add the adapters to
     * @return The builder
     */
    static Jsonb.Builder register(final Jsonb.Builder aBuilder) {
        return aBuilder.add(ImageContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, ImageContent.class))
          .add(VideoContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, VideoContent.class))
          .add(SoundContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, SoundContent.class))
          .add(TextContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, TextContent.class))
          .add(DatasetContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, DatasetContent.class))
          .add(ModelContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, ModelContent.class))
          .add(CanvasContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, CanvasContent.class))
          .add(TextualBody.class, jsonb -> new ContentResourceAdapter<>(jsonb, TextualBody.class))
          .add(OtherContent.class, jsonb -> new ContentResourceAdapter<>(jsonb, OtherContent.class))
          .add(ContentResource.class, AnyContentResourceAdapter::new);
    }

    @Override
    public T fromJson(final JsonReader aReader) {
        final JsonTree node = JsonTrees.read(aReader);
        return myType.cast(ContentResources.fromTree(myJsonb, node, myType));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final T aResource) {
        if (aResource == null) {
            aWriter.nullValue();
        } else {
            ContentResources.write(myJsonb, aWriter, aResource);
        }
    }
}
