
package info.freelibrary.iiif.presentation.v3.properties;

import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.jsonb.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.warnings.JDK;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A linking class that specific linking properties can extend.
 */
abstract class AbstractLinkProperty<T extends AbstractLinkProperty<T>> implements Localized<T> {

    /** The linking property logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractLinkProperty.class, MessageCodes.BUNDLE);

    /** The link property label. */
    protected Label myLabel;

    /** The link property format. */
    private MediaType myFormat;

    /** The link property ID. */
    private String myID;

    /** The link property languages. */
    private List<String> myLanguages;

    /** The link property profile. */
    private String myProfile;

    /** The link property type. */
    private String myType;

    /**
     * Creates an empty link property, for a subclass to fill in.
     */
    protected AbstractLinkProperty() {
        // This is intentionally empty
    }

    /**
     * Creates an abstract link property with a supplied type.
     *
     * @param aType The type of property
     */
    protected AbstractLinkProperty(final String aType) {
        myType = Objects.requireNonNull(aType);
    }

    /**
     * Creates an abstract link property.
     *
     * @param aID An ID
     * @param aType A resource type
     */
    protected AbstractLinkProperty(final String aID, final String aType) {
        this(aType);
        myID = UriUtils.checkID(aID, false);
    }

    /**
     * Creates an abstract link property.
     *
     * @param aID An ID
     * @param aType A resource type
     * @param aLabel A label
     */
    protected AbstractLinkProperty(final String aID, final String aType, final Label aLabel) {
        this(aID, aType);
        myLabel = Objects.requireNonNull(aLabel);
    }

    /**
     * Creates a new link property from another.
     *
     * @param aProperty The property to copy
     */
    protected AbstractLinkProperty(final AbstractLinkProperty<T> aProperty) {
        myID = aProperty.myID; // String

        if (aProperty.myLabel != null) {
            myLabel = aProperty.myLabel.copy();
        }

        myFormat = aProperty.myFormat; // Immutable
        myProfile = aProperty.myProfile; // String
        myType = aProperty.myType; // String

        if (aProperty.myLanguages != null) {
            myLanguages = new ArrayList<>(aProperty.myLanguages); // Strings
        }
    }

    /**
     * Tests whether the supplied object is equal to this one.
     *
     * @return True if the objects are equal; else, false
     */
    @Override
    @SuppressWarnings({ JDK.UNCHECKED })
    public boolean equals(final Object aObject) {
        final AbstractLinkProperty<T> other;

        if (this == aObject) {
            return true;
        }

        if (aObject == null || getClass() != aObject.getClass()) {
            return false;
        }

        other = (AbstractLinkProperty<T>) aObject;

        return Objects.equals(myID, other.getID()) && Objects.equals(myType, other.getType()) &&
                Objects.equals(Optional.ofNullable(myFormat), other.getFormat()) &&
                Objects.equals(Optional.ofNullable(myProfile), other.getProfile()) &&
                Objects.equals(myLabel, other.myLabel) && Objects.equals(getLanguages(), other.getLanguages());
    }

    /**
     * Gets format as a media type.
     *
     * @return An optional media type format
     */
    public Optional<MediaType> getFormat() {
        return Optional.ofNullable(myFormat);
    }

    /**
     * Sets format.
     *
     * @param aFormat A resource's format
     * @return The resource whose format is being set
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setFormat(final MediaType aFormat) {
        myFormat = aFormat;
        return (T) this;
    }

    /**
     * Gets the ID.
     *
     * @return An ID
     */
    public String getID() {
        return myID;
    }

    /**
     * Sets the ID.
     *
     * @param aID An ID
     * @return The resource whose ID is being set
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setID(final String aID) {
        myID = UriUtils.checkID(aID, false);
        return (T) this;
    }

    /**
     * Gets the resource's languages.
     *
     * @return A list of the resource's languages
     */
    @Override
    public List<String> getLanguages() {
        if (myLanguages == null) {
            myLanguages = new ArrayList<>();
        }

        return myLanguages;
    }

    /**
     * Gets the profile.
     *
     * @return An optional profile URI
     */
    public Optional<String> getProfile() {
        return Optional.ofNullable(myProfile);
    }

    /**
     * Sets the profile.
     *
     * @param aProfile A profile
     * @return The resource whose profile is being set
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setProfile(final String aProfile) {
        myProfile = UriUtils.checkID(aProfile, false);
        return (T) this;
    }

    /**
     * Gets the resource type.
     *
     * @return The resource type
     */
    public String getType() {
        return myType;
    }

    /**
     * Sets the resource type.
     *
     * @param aType A resource type
     * @return The resource whose type is being set
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setType(final String aType) {
        myType = Objects.requireNonNull(aType);
        return (T) this;
    }

    /**
     * Gets a hash code for this property.
     *
     * @return A hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(myID, myType, myFormat, myProfile, myLabel, getLanguages());
    }

    /**
     * Sets the descriptive label.
     *
     * @param aLabel A descriptive label
     * @return The resource whose label is being set
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setLabel(final Label aLabel) {
        myLabel = Objects.requireNonNull(aLabel);
        return (T) this;
    }

    /**
     * Returns a JSON string representing this resource.
     *
     * @return A JSON string representing this resource
     */
    @Override
    public String toString() {
        return IIIFJsonb.fromEnvironment().toJsonPretty(this);
    }
}
