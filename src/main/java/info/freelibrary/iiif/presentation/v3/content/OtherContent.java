
package info.freelibrary.iiif.presentation.v3.content;

import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonException;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.io.StringWriter;
import java.util.Objects;
import java.util.Optional;

/**
 * A content resource for other types of resources than those described by the
 * <a href="http://iiif.io/api/presentation/3/">IIIF Presentation API</a> specification. The format returned by this
 * class is always JSON. Look in the resource's JSON if the wrapped content has a format in its JSON representation.
 */
public class OtherContent implements ContentResource<OtherContent> {

    /** Reads and writes the wrapped JSON, keeping nulls and empty values. */
    private static final Jsonb JSONB = Jsonb.builder().serializeNulls(true).serializeEmpty(true).build();

    /**
     * The ID for other content.
     */
    private String myID;

    /**
     * The other content's JSON, as compact JSON text.
     */
    private String myJSON;

    /**
     * The type for other content.
     */
    private String myType;

    /**
     * Creates a generic content resource from JSON text.
     *
     * @param aJson Unspecified JSON text
     * @throws IllegalArgumentException If the text isn't valid JSON
     */
    public OtherContent(final String aJson) {
        myJSON = initializeObject(aJson);
    }

    @Override
    public OtherContent copy() {
        return new OtherContent(myJSON);
    }

    @Override
    public Optional<MediaType> getFormat() {
        return Optional.of(MediaType.APPLICATION_JSON);
    }

    @Override
    public String getID() {
        return myID;
    }

    /**
     * Gets a compact JSON text representation of this resource.
     *
     * @return The JSON text of this content resource
     */
    public String toJSON() {
        return myJSON;
    }

    /**
     * Gets the JSON of this resource, as compact JSON text. This is the same as {@link #toJSON()}.
     *
     * @return The JSON text of this content resource
     */
    public String getJSON() {
        return myJSON;
    }

    @Override
    public Optional<String> getType() {
        return Optional.ofNullable(myType);
    }

    @Override
    public OtherContent setFormat(final MediaType aMediaType) {
        // Our other content is always JSON because it's just a wrapper for JSON
        return this;
    }

    @Override
    public OtherContent setID(final String aID) {
        myID = UriUtils.checkID(aID, false);
        return this;
    }

    /**
     * Replaces the content of this resource with the supplied JSON text.
     *
     * @param aJson JSON text
     * @return This content
     * @throws IllegalArgumentException If the text isn't valid JSON
     */
    public OtherContent setJSON(final String aJson) {
        myJSON = initializeObject(aJson);
        return this;
    }

    /**
     * Copies the supplied JSON text as compact JSON, reading the ID and type, if there are any, along the way. The copy
     * keeps every value as written, including nulls and the form of numbers. An ID or type that the JSON doesn't have
     * is left as it was.
     *
     * @param aJson JSON text
     * @return The JSON as compact text
     * @throws IllegalArgumentException If the text isn't valid JSON
     */
    private String initializeObject(final String aJson) {
        final StringWriter text = new StringWriter();

        try (JsonReader reader = JSONB.reader(Objects.requireNonNull(aJson)); JsonWriter writer = JSONB.writer(text)) {
            writer.serializeNulls(true);
            writer.serializeEmpty(true);
            copy(reader, writer, true);
        } catch (final JsonException details) {
            throw new IllegalArgumentException(details.getMessage(), details);
        }

        return text.toString();
    }

    /**
     * Copies the value at the reader's position to the writer.
     *
     * @param aReader A JSON reader positioned at a value
     * @param aWriter A JSON writer
     * @param aTopLevel Whether the value is the resource itself, whose ID and type are read
     * @throws IllegalStateException If the reader is at a token that isn't a value
     */
    private void copy(final JsonReader aReader, final JsonWriter aWriter, final boolean aTopLevel) {
        switch (aReader.currentToken()) {
            case BEGIN_OBJECT -> copyObject(aReader, aWriter, aTopLevel);
            case BEGIN_ARRAY -> copyArray(aReader, aWriter);
            case STRING -> aWriter.value(aReader.readString());
            case NUMBER -> aWriter.value(aReader.readDecimal());
            case BOOLEAN -> aWriter.value(aReader.readBoolean());
            case NULL -> {
                aReader.skipValue();
                aWriter.nullValue();
            }
            default -> throw new IllegalStateException("Unexpected JSON token: " + aReader.currentToken());
        }
    }

    /**
     * Copies the object at the reader's position to the writer.
     *
     * @param aReader A JSON reader positioned at an object
     * @param aWriter A JSON writer
     * @param aTopLevel Whether the object is the resource itself, whose ID and type are read
     */
    private void copyObject(final JsonReader aReader, final JsonWriter aWriter, final boolean aTopLevel) {
        aReader.beginObject();
        aWriter.beginObject();

        while (aReader.hasNextField()) {
            final String name = aReader.nextField();

            aWriter.name(name);

            if (aTopLevel && aReader.currentToken() == JsonReader.Token.STRING
                    && (JsonKeys.ID.equals(name) || JsonKeys.TYPE.equals(name))) {
                aWriter.value(readIdOrType(name, aReader.readString()));
            } else {
                copy(aReader, aWriter, false);
            }
        }

        aReader.endObject();
        aWriter.endObject();
    }

    /**
     * Copies the array at the reader's position to the writer.
     *
     * @param aReader A JSON reader positioned at an array
     * @param aWriter A JSON writer
     */
    private void copyArray(final JsonReader aReader, final JsonWriter aWriter) {
        aReader.beginArray();
        aWriter.beginArray();

        while (aReader.hasNextElement()) {
            copy(aReader, aWriter, false);
        }

        aReader.endArray();
        aWriter.endArray();
    }

    /**
     * Records the resource's ID or type.
     *
     * @param aName The field name, {@code id} or {@code type}
     * @param aValue The field's value
     * @return The value
     */
    private String readIdOrType(final String aName, final String aValue) {
        if (JsonKeys.ID.equals(aName)) {
            myID = UriUtils.checkID(aValue, true);
        } else {
            myType = aValue;
        }

        return aValue;
    }

}
