package info.freelibrary.iiif.presentation.v3.jsonb;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlace;
import info.freelibrary.iiif.presentation.v3.properties.Start;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;

/**
 * An avaje adapter for manifests, using only the public model API. The manifest is read as a tree by
 * {@link ManifestReader} and written by {@link ManifestWriter}.
 */
public final class ManifestAdapter implements JsonAdapter<Manifest> {

    /** Builds manifests from their trees. */
    private final ManifestReader myReader;

    /** Writes manifests. */
    private final ManifestWriter myWriter;

    /**
     * Creates a manifest adapter.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a manifest
     */
    public ManifestAdapter(final Jsonb aJsonb) {
        myReader = new ManifestReader(aJsonb);
        myWriter = new ManifestWriter(aJsonb);
    }

    /**
     * Registers the adapters for manifests and starts.
     *
     * @param aBuilder The builder to add the adapters to
     * @return The builder
     */
    static Jsonb.Builder register(final Jsonb.Builder aBuilder) {
        return aBuilder.add(Manifest.class, jsonb -> new ManifestAdapter(jsonb))
                .add(Start.class, jsonb -> new StartAdapter(jsonb.adapter(Selector.class)))
                .add(Range.class, jsonb -> new RangeAdapter(jsonb))
                .add(NavPlace.class, jsonb -> new NavPlaceAdapter());
    }

    @Override
    public Manifest fromJson(final JsonReader aReader) {
        final JsonNode node = JacksonBridgeAdapter.readTree(aReader);

        return myReader.read(node);
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Manifest aManifest) {
        myWriter.write(aWriter, aManifest);
    }
}
