package info.freelibrary.iiif.presentation.v3.utils.json;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;

/**
 * A JSONB adapter for see also link properties, built through the public {@link SeeAlso} API.
 */
public final class SeeAlsoAdapter implements JsonAdapter<SeeAlso> {

    /** The codec for the fields shared by link properties. */
    private final LinkFieldsCodec myCodec;

    /**
     * Creates a see also adapter.
     *
     * @param aJsonb The avaje JSON configuration
     */
    public SeeAlsoAdapter(final Jsonb aJsonb) {
        myCodec = new LinkFieldsCodec(aJsonb);
    }

    @Override
    public SeeAlso fromJson(final JsonReader aReader) {
        final LinkFields fields = myCodec.read(aReader);
        final SeeAlso seeAlso = new SeeAlso(fields.id(), fields.type());

        if (fields.label() != null) {
            seeAlso.setLabel(fields.label());
        }

        if (fields.format() != null) {
            seeAlso.setFormat(fields.format());
        }

        if (fields.profile() != null) {
            seeAlso.setProfile(fields.profile());
        }

        if (fields.languages() != null && !fields.languages().isEmpty()) {
            seeAlso.setLanguages(fields.languages());
        }

        return seeAlso;
    }

    @Override
    public void toJson(final JsonWriter aWriter, final SeeAlso aSeeAlso) {
        if (aSeeAlso == null) {
            aWriter.nullValue();
        } else {
            myCodec.write(aWriter, new LinkFields(aSeeAlso.getID(), aSeeAlso.getType(),
                    aSeeAlso.getLabel().orElse(null), aSeeAlso.getFormat().orElse(null),
                    aSeeAlso.getProfile().orElse(null), aSeeAlso.getLanguages()));
        }
    }
}
