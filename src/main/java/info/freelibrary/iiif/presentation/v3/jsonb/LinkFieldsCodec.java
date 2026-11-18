package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.List;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;
import io.avaje.jsonb.Types;

import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Reads and writes the JSON fields that homepage, see also and rendering link properties share.
 */
final class LinkFieldsCodec {

    /** The adapter used for labels. */
    private final JsonAdapter<Label> myLabelAdapter;

    /** The adapter used for formats. */
    private final JsonAdapter<MediaType> myFormatAdapter;

    /** The adapter used for languages. */
    private final JsonAdapter<List<String>> myLanguagesAdapter;

    /**
     * Creates a link fields codec.
     *
     * @param aJsonb The avaje JSON configuration
     */
    LinkFieldsCodec(final Jsonb aJsonb) {
        myLabelAdapter = aJsonb.adapter(Label.class);
        myFormatAdapter = aJsonb.adapter(MediaType.class);
        myLanguagesAdapter = aJsonb.adapter(Types.listOf(String.class));
    }

    /**
     * Reads the shared link fields from an object, skipping any field it doesn't know.
     *
     * @param aReader The JSON reader positioned at the start of the object
     * @return The link fields
     */
    LinkFields read(final JsonReader aReader) {
        final FieldReader fields = new FieldReader();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            fields.read(aReader.nextField(), aReader);
        }

        aReader.endObject();

        return fields.toLinkFields();
    }

    /**
     * Writes the shared link fields in the same order as Jackson, omitting absent and empty values.
     *
     * @param aWriter The JSON writer
     * @param aFields The link fields to write
     */
    void write(final JsonWriter aWriter, final LinkFields aFields) {
        aWriter.beginObject();
        writeString(aWriter, JsonKeys.ID, aFields.id());
        writeString(aWriter, JsonKeys.TYPE, aFields.type());

        if (aFields.label() != null) {
            aWriter.name(JsonKeys.LABEL);
            myLabelAdapter.toJson(aWriter, aFields.label());
        }

        if (aFields.format() != null) {
            aWriter.name(JsonKeys.FORMAT);
            myFormatAdapter.toJson(aWriter, aFields.format());
        }

        writeString(aWriter, JsonKeys.PROFILE, aFields.profile());

        if (aFields.languages() != null && !aFields.languages().isEmpty()) {
            aWriter.name(JsonKeys.LANGUAGE);
            myLanguagesAdapter.toJson(aWriter, aFields.languages());
        }

        aWriter.endObject();
    }

    /**
     * Writes a string field when it has a value.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The field value
     */
    private static void writeString(final JsonWriter aWriter, final String aName, final String aValue) {
        if (aValue != null) {
            aWriter.name(aName);
            aWriter.value(aValue);
        }
    }

    /**
     * Reads a JSON value that may be null.
     *
     * @param aReader The JSON reader
     * @return The value, or {@code null}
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
     * Collects link fields while streaming and builds the matching link fields.
     */
    private final class FieldReader {

        /** The link ID. */
        private String myID;

        /** The link type. */
        private String myType;

        /** The link label. */
        private Label myLabel;

        /** The link format. */
        private MediaType myFormat;

        /** The link profile. */
        private String myProfile;

        /** The link languages. */
        private List<String> myLanguages;

        /**
         * Reads one field into this reader.
         *
         * @param aName The field name
         * @param aReader The JSON reader positioned at the field's value
         */
        void read(final String aName, final JsonReader aReader) {
            switch (aName) {
                case JsonKeys.ID -> myID = readString(aReader);
                case JsonKeys.TYPE -> myType = readString(aReader);
                case JsonKeys.LABEL -> myLabel = readValue(aReader, myLabelAdapter);
                case JsonKeys.FORMAT -> myFormat = readValue(aReader, myFormatAdapter);
                case JsonKeys.PROFILE -> myProfile = readString(aReader);
                case JsonKeys.LANGUAGE -> myLanguages = readValue(aReader, myLanguagesAdapter);
                default -> aReader.skipValue();
            }
        }

        /**
         * Builds the link fields that have been read.
         *
         * @return The link fields
         */
        LinkFields toLinkFields() {
            return new LinkFields(myID, myType, myLabel, myFormat, myProfile, myLanguages);
        }
    }
}
