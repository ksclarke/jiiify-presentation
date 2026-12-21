package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlace;
import info.freelibrary.iiif.presentation.v3.properties.Start;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * An avaje adapter for manifests, using only the public model API. The manifest is read as a tree by
 * {@link ManifestReader} and written by {@link ManifestWriter}.
 */
public final class ManifestAdapter implements JsonAdapter<Manifest> {

    /** Builds manifests from their trees. */
    private final ManifestReader myReader;

    /** Writes manifests. */
    private final ManifestWriter myWriter;

    /** The JSON binding that holds the adapters for the values in a manifest. */
    private final Jsonb myJsonb;

    /**
     * Creates a manifest adapter.
     *
     * @param aJsonb The JSON binding that holds the adapters for the values in a manifest
     */
    public ManifestAdapter(final Jsonb aJsonb) {
        myReader = new ManifestReader(aJsonb);
        myWriter = new ManifestWriter(aJsonb);
        myJsonb = aJsonb;
    }

    /**
     * Registers the adapters for manifests and starts.
     *
     * @param aBuilder The builder to add the adapters to
     * @return The builder
     */
    static Jsonb.Builder register(final Jsonb.Builder aBuilder) {
        return aBuilder.add(Manifest.class, ManifestAdapter::new)
          .add(Start.class, jsonb -> new StartAdapter(jsonb.adapter(Selector.class)))
          .add(Range.class, RangeAdapter::new)
          .add(NavPlace.class, jsonb -> new NavPlaceAdapter());
    }

    @Override
    public Manifest fromJson(final JsonReader aReader) {
        return myReader.read(myJsonb, JsonTrees.read(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Manifest aManifest) {
        myWriter.write(myJsonb, aWriter, aManifest);
    }
}
