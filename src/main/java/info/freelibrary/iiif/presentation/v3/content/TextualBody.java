
package info.freelibrary.iiif.presentation.v3.content;

import static info.freelibrary.util.Constants.*;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.id.SkolemIriFactory;
import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Text that can be embedded in the body of an annotation. This is different from {@code TextContent}, which is external
 * text referenced in an annotation's body.
 */
public class TextualBody implements ContentResource {

    /** The TextualBody uses serializable IDs. */
    private boolean hasSerializableID;

    /**
     * The TextualBody's format.
     */
    private MediaType myFormat;

    /**
     * The TextualBody's ID.
     */
    private String myID;

    /**
     * The TextualBody's locale.
     */
    private Locale myLocale;

    /**
     * The purpose of the textual body.
     */
    private Purpose myPurpose;

    /**
     * The TextualBody's value.
     */
    private String myValue;

    /**
     * Creates a new textual body for an annotation.
     */
    public TextualBody() {
        // This is intentionally left empty
    }

    /**
     * Creates a new textual body for an annotation, supplying an ID factory for ID creation.
     *
     * @param aFactory A {@code SkolemIriFactory} that can create IDs
     */
    public TextualBody(final SkolemIriFactory aFactory) {
        hasSerializableID = aFactory.createsSerializableIDs();
        myID = aFactory.getSkolemIRI().toString();
    }

    /**
     * Copy constructor for a textual body.
     *
     * @param aTextualBody The textual body to copy
     */
    public TextualBody(final TextualBody aTextualBody) {
        hasSerializableID = aTextualBody.hasSerializableID;
        myID = aTextualBody.getID();
        aTextualBody.getFormat().ifPresent(format -> myFormat = format);
        aTextualBody.getPurpose().ifPresent(purpose -> myPurpose = purpose);
        myValue = aTextualBody.getValue();
        myLocale = aTextualBody.myLocale;
    }

    @Override
    public TextualBody copy() {
        return new TextualBody(this);
    }

    /**
     * Gets TextualBody's format as a media type.
     *
     * @return An optional media type form of format
     */
    @Override
    public Optional<MediaType> getFormat() {
        return Optional.ofNullable(myFormat);
    }

    /**
     * Gets the ID of the TextualBody if it's serializable and has an ID; else, an empty string is returned. The empty
     * string is ignored when the object is serialized to JSON.
     *
     * @return A serializable ID
     */
    @Override
    public String getID() {
        return hasSerializableID && myID != null ? myID : EMPTY;
    }

    /**
     * Gets the TextualBody's ISO-639 language code.
     *
     * @return This TextualBody
     */
    public Optional<String> getLanguage() {
        return myLocale == null ? Optional.empty() : Optional.of(myLocale.toLanguageTag());
    }

    /**
     * Gets the purpose of the textual body.
     *
     * @return The purpose of the textual body
     */
    public Optional<Purpose> getPurpose() {
        return Optional.ofNullable(myPurpose);
    }

    @Override
    public Optional<String> getType() {
        return Optional.of(ResourceTypes.TEXTUAL_BODY);
    }

    /**
     * Gets the TextualBody's text value.
     *
     * @return The text value
     */
    public String getValue() {
        return myValue;
    }

    /**
     * Indicates whether the ID should be serialized.
     *
     * @param aBoolFlag True if the ID should be serialized; else, false
     * @return This TextualBody
     */
    public TextualBody serializeID(final boolean aBoolFlag) {
        hasSerializableID = aBoolFlag;
        return this;
    }

    /**
     * Sets format of the TextualBody.
     *
     * @param aMediaType A TextualBody's format in MediaType form
     * @return This TextualBody
     */
    @Override
    public TextualBody setFormat(final MediaType aMediaType) {
        myFormat = Objects.requireNonNull(aMediaType);
        return this;
    }

    /**
     * Sets an ID that should be serialized into JSON.
     *
     * @param aID A serializable ID
     * @return This TextualBody
     */
    @Override
    public TextualBody setID(final String aID) {
        myID = UriUtils.checkID(aID, false);
        hasSerializableID = true;
        return this;
    }

    /**
     * Sets the TextualBody's ISO-639 language code.
     *
     * @param aLangTag A ISO-639 language code
     * @return This TextualBody
     */
    public TextualBody setLanguage(final String aLangTag) {
        myLocale = Locale.forLanguageTag(aLangTag);
        return this;
    }

    /**
     * Sets the purpose of the textual body.
     *
     * @param aPurpose The purpose of the textual body
     * @return This textual body
     */
    public TextualBody setPurpose(final Purpose aPurpose) {
        myPurpose = aPurpose;
        return this;
    }

    /**
     * Gets the TextualBody's text value.
     *
     * @param aValue A text value
     * @return This TextualBody
     */
    public TextualBody setValue(final String aValue) {
        myValue = aValue;
        return this;
    }

    /**
     * Gets a JSON string representation of the textual body.
     *
     * @return A JSON string representation of the textual body
     * @throws RuntimeException If there is trouble serializing the textual body as JSON
     */
    @Override
    public String toString() {
        return IIIFJsonb.standard().toJsonPretty(this);
    }
}
