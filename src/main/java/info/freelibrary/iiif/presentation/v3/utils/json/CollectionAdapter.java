package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AnnotationCollection;
import info.freelibrary.iiif.presentation.v3.Collection;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * An avaje adapter for collections, using only the public model API. The collection is read as a tree by
 * {@link CollectionReader} and written by {@link CollectionWriter}.
 */
public final class CollectionAdapter implements JsonAdapter<Collection> {

    /** Builds collections from their trees. */
    private final CollectionReader myReader;

    /** Writes collections. */
    private final CollectionWriter myWriter;

    /**
     * Creates a collection adapter.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a collection
     */
    public CollectionAdapter(final Jsonb aJsonb) {
        myReader = new CollectionReader(aJsonb);
        myWriter = new CollectionWriter(aJsonb);
    }

    /**
     * Registers the adapters for collections, collection items and annotation collections.
     *
     * @param aBuilder The builder to add the adapter to
     * @param aUseURIs Whether annotation collection pages are written as URI strings
     * @return The builder
     */
    static Jsonb.Builder register(final Jsonb.Builder aBuilder, final boolean aUseURIs) {
        return aBuilder.add(Collection.class, CollectionAdapter::new)
                .add(Collection.Item.class, CollectionItemAdapter::new)
                .add(AnnotationCollection.class, jsonb -> new AnnotationCollectionAdapter(jsonb, aUseURIs));
    }

    @Override
    public Collection fromJson(final JsonReader aReader) {
        return myReader.read(JsonTrees.read(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Collection aCollection) {
        myWriter.write(aWriter, aCollection);
    }
}
