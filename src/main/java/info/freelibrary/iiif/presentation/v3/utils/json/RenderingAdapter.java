package info.freelibrary.iiif.presentation.v3.utils.json;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.properties.Rendering;

/**
 * A JSONB adapter for rendering link properties, built through the public {@link Rendering} API.
 */
public final class RenderingAdapter implements JsonAdapter<Rendering> {

    /** The codec for the fields shared by link properties. */
    private final LinkFieldsCodec myCodec;

    /**
     * Creates a rendering adapter.
     *
     * @param aJsonb The avaje JSON configuration
     */
    public RenderingAdapter(final Jsonb aJsonb) {
        myCodec = new LinkFieldsCodec(aJsonb);
    }

    @Override
    public Rendering fromJson(final JsonReader aReader) {
        final LinkFields fields = myCodec.read(aReader);

        if (fields.label() == null) {
            throw new IllegalArgumentException("A rendering requires a label");
        }

        final Rendering rendering = new Rendering(fields.id(), fields.type(), fields.label());

        if (fields.format() != null) {
            rendering.setFormat(fields.format());
        }

        if (fields.profile() != null) {
            rendering.setProfile(fields.profile());
        }

        if (fields.languages() != null && !fields.languages().isEmpty()) {
            rendering.setLanguages(fields.languages());
        }

        return rendering;
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Rendering aRendering) {
        if (aRendering == null) {
            aWriter.nullValue();
        } else {
            myCodec.write(aWriter, new LinkFields(aRendering.getID(), aRendering.getType(), aRendering.getLabel(),
                    aRendering.getFormat().orElse(null), aRendering.getProfile().orElse(null),
                    aRendering.getLanguages()));
        }
    }
}
