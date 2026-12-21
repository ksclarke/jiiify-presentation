package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.ArrayList;
import java.util.List;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * A JSONB adapter for providers, built through the public {@link Provider} API.
 */
public final class ProviderAdapter implements JsonAdapter<Provider> {

    /** The adapter used for labels. */
    private final JsonAdapter<Label> myLabelAdapter;

    /** The adapter used for homepages. */
    private final JsonAdapter<Homepage> myHomepageAdapter;

    /** The adapter used for logos. */
    private final JsonAdapter<ImageContent> myLogoAdapter;

    /** The adapter used for see also references. */
    private final JsonAdapter<SeeAlso> mySeeAlsoAdapter;

    /**
     * Creates a provider adapter.
     *
     * @param aJsonb The avaje JSON configuration
     */
    public ProviderAdapter(final Jsonb aJsonb) {
        myLabelAdapter = aJsonb.adapter(Label.class);
        myHomepageAdapter = aJsonb.adapter(Homepage.class);
        myLogoAdapter = aJsonb.adapter(ImageContent.class);
        mySeeAlsoAdapter = aJsonb.adapter(SeeAlso.class);
    }

    @Override
    public Provider fromJson(final JsonReader aReader) {
        final ProviderFields fields = new ProviderFields();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            fields.read(aReader.nextField(), aReader);
        }

        aReader.endObject();

        return fields.toProvider();
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Provider aProvider) {
        if (aProvider == null) {
            aWriter.nullValue();
        } else {
            aWriter.beginObject();
            aWriter.name(JsonKeys.ID);
            aWriter.value(aProvider.getID());
            aWriter.name(JsonKeys.TYPE);
            aWriter.value(aProvider.getType());
            aWriter.name(JsonKeys.LABEL);
            myLabelAdapter.toJson(aWriter, aProvider.getLabel());
            writeList(aWriter, JsonKeys.HOMEPAGE, aProvider.getHomepages(), myHomepageAdapter);
            writeList(aWriter, JsonKeys.LOGO, aProvider.getLogos(), myLogoAdapter);
            writeList(aWriter, JsonKeys.SEE_ALSO, aProvider.getSeeAlsoRefs(), mySeeAlsoAdapter);
            aWriter.endObject();
        }
    }

    /**
     * Writes a named list of values, if the list is not empty.
     *
     * @param <T> The type of value
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValues The values
     * @param aAdapter The adapter for each value
     */
    private static <T> void writeList(final JsonWriter aWriter, final String aName, final List<T> aValues,
            final JsonAdapter<T> aAdapter) {
        if (!aValues.isEmpty()) {
            aWriter.name(aName);
            aWriter.beginArray();
            aValues.forEach(value -> aAdapter.toJson(aWriter, value));
            aWriter.endArray();
        }
    }

    /**
     * Reads a JSON string that may be null.
     *
     * @param aReader The JSON reader
     * @return The string, or {@code null}
     */
    private static String readString(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        return aReader.readString();
    }

    /**
     * Reads a JSON value that may be null using the supplied adapter.
     *
     * @param <T> The type of value
     * @param aReader The JSON reader
     * @param aAdapter The adapter for the value
     * @return The value, or {@code null}
     */
    private static <T> T readValue(final JsonReader aReader, final JsonAdapter<T> aAdapter) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        return aAdapter.fromJson(aReader);
    }

    /**
     * Reads a value that may be a single object or an array of objects.
     *
     * @param <T> The type of value
     * @param aReader The JSON reader
     * @param aAdapter The adapter for each value
     * @return The values, which is empty for a null value
     */
    private static <T> List<T> readList(final JsonReader aReader, final JsonAdapter<T> aAdapter) {
        final List<T> values = new ArrayList<>();

        if (aReader.isNullValue()) {
            aReader.skipValue();
        } else if (aReader.currentToken() == JsonReader.Token.BEGIN_ARRAY) {
            aReader.beginArray();

            while (aReader.hasNextElement()) {
                values.add(aAdapter.fromJson(aReader));
            }

            aReader.endArray();
        } else {
            values.add(aAdapter.fromJson(aReader));
        }

        return values;
    }

    /**
     * Collects provider fields while streaming and builds the provider from them.
     */
    private final class ProviderFields {

        /** The provider ID. */
        private String myID;

        /** The provider label. */
        private Label myLabel;

        /** The provider homepages. */
        private List<Homepage> myHomepages = new ArrayList<>();

        /** The provider logos. */
        private List<ImageContent> myLogos = new ArrayList<>();

        /** The provider see also references. */
        private List<SeeAlso> mySeeAlsoRefs = new ArrayList<>();

        /**
         * Reads one field into this reader, skipping any field it doesn't know.
         *
         * @param aName The field name
         * @param aReader The JSON reader positioned at the field's value
         */
        void read(final String aName, final JsonReader aReader) {
            switch (aName) {
                case JsonKeys.ID -> myID = readString(aReader);
                case JsonKeys.TYPE -> checkType(readString(aReader));
                case JsonKeys.LABEL -> myLabel = readValue(aReader, myLabelAdapter);
                case JsonKeys.HOMEPAGE -> myHomepages = readList(aReader, myHomepageAdapter);
                case JsonKeys.LOGO -> myLogos = readList(aReader, myLogoAdapter);
                case JsonKeys.SEE_ALSO -> mySeeAlsoRefs = readList(aReader, mySeeAlsoAdapter);
                default -> aReader.skipValue();
            }
        }

        /**
         * Builds the provider from the fields that have been read.
         *
         * @return The provider
         * @throws IllegalArgumentException If the provider has no label
         */
        Provider toProvider() {
            if (myLabel == null) {
                throw new IllegalArgumentException("A provider requires a label: " + myID);
            }

            final Provider provider = new Provider(myID, myLabel);

            if (!myHomepages.isEmpty()) {
                provider.setHomepages(myHomepages);
            }

            if (!myLogos.isEmpty()) {
                provider.setLogos(myLogos);
            }

            if (!mySeeAlsoRefs.isEmpty()) {
                provider.setSeeAlsoRefs(mySeeAlsoRefs);
            }

            return provider;
        }

        /**
         * Checks that a provider's type is the one the model allows.
         *
         * @param aType The type read from the JSON
         * @throws IllegalArgumentException If the type is not {@code Agent}
         */
        private void checkType(final String aType) {
            if (!ResourceTypes.AGENT.equals(aType)) {
                throw new IllegalArgumentException("A provider must have the type " + ResourceTypes.AGENT + ": " +
                        aType);
            }
        }
    }
}
