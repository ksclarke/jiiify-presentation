package info.freelibrary.iiif.presentation.v3.utils.json;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.properties.Homepage;

/**
 * A JSONB adapter for homepage link properties, built through the public {@link Homepage} API.
 */
public final class HomepageAdapter implements JsonAdapter<Homepage> {

    /** The codec for the fields shared by link properties. */
    private final LinkFieldsCodec myCodec;

    /**
     * Creates a homepage adapter.
     *
     * @param aJsonb The avaje JSON configuration
     */
    public HomepageAdapter(final Jsonb aJsonb) {
        myCodec = new LinkFieldsCodec(aJsonb);
    }

    @Override
    public Homepage fromJson(final JsonReader aReader) {
        final LinkFields fields = myCodec.read(aReader);

        if (fields.label() == null) {
            throw new IllegalArgumentException("A homepage requires a label");
        }

        final Homepage homepage = new Homepage(fields.id(), fields.label());

        if (fields.type() != null) {
            homepage.setType(fields.type());
        }

        if (fields.format() != null) {
            homepage.setFormat(fields.format());
        }

        if (fields.profile() != null) {
            homepage.setProfile(fields.profile());
        }

        if (fields.languages() != null && !fields.languages().isEmpty()) {
            homepage.setLanguages(fields.languages());
        }

        return homepage;
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Homepage aHomepage) {
        if (aHomepage == null) {
            aWriter.nullValue();
        } else {
            myCodec.write(aWriter, new LinkFields(aHomepage.getID(), aHomepage.getType(), aHomepage.getLabel(),
                    aHomepage.getFormat().orElse(null), aHomepage.getProfile().orElse(null),
                    aHomepage.getLanguages()));
        }
    }
}
