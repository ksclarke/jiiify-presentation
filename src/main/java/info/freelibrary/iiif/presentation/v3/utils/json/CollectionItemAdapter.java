package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Collection;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * An avaje adapter for a single collection item, so an item can be serialized on its own (as
 * {@link Collection.Item#toString()} does). Items inside a collection are read and written by the same code, in
 * {@link CollectionReader} and {@link CollectionWriter}.
 */
final class CollectionItemAdapter implements JsonAdapter<Collection.Item> {

    /** Builds collection items from their trees. */
    private final CollectionReader myReader;

    /** Writes collection items. */
    private final CollectionWriter myWriter;

    /**
     * Creates a collection item adapter.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a collection item
     */
    CollectionItemAdapter(final Jsonb aJsonb) {
        myReader = new CollectionReader(aJsonb);
        myWriter = new CollectionWriter(aJsonb);
    }

    @Override
    public Collection.Item fromJson(final JsonReader aReader) {
        return myReader.toItem(JsonTrees.read(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Collection.Item aItem) {
        myWriter.writeItem(aWriter, aItem);
    }
}
