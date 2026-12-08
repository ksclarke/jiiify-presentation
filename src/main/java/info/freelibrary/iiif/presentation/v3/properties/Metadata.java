
package info.freelibrary.iiif.presentation.v3.properties;

import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import java.util.Objects;

/**
 * A metadata property with a label and value.
 */
public class Metadata {

    /** The metadata logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(Metadata.class, MessageCodes.BUNDLE);

    /** The metadata label. */
    private Label myLabel;

    /** The metadata value. */
    private Value myValue;

    /**
     * Creates a metadata property from the supplied label and value.
     *
     * @param aLabel A label
     * @param aValue A value
     */
    public Metadata(final Label aLabel, final Value aValue) {
        Objects.requireNonNull(aLabel, LOGGER.getMessage(MessageCodes.JPA_002));
        Objects.requireNonNull(aValue, LOGGER.getMessage(MessageCodes.JPA_022));

        myLabel = aLabel;
        myValue = aValue;
    }

    /**
     * Creates a metadata property from the supplied label and value.
     *
     * @param aLabel A label
     * @param aValue A value
     */
    public Metadata(final String aLabel, final String aValue) {
        this(new Label(aLabel), new Value(aValue));
    }

    /**
     * Creates a metadata property from another metadata property.
     *
     * @param aMetadata A metadata property to deep copy
     */
    public Metadata(final Metadata aMetadata) {
        this(aMetadata.myLabel.copy(), aMetadata.myValue.copy());
    }

    /**
     * Creates a copy of this metadata.
     *
     * @return A copy of this metadata
     */
    public Metadata copy() {
        return new Metadata(this);
    }

    /**
     * Gets the label for the metadata property.
     *
     * @return The label for the metadata property
     */
    public Label getLabel() {
        return myLabel;
    }

    /**
     * Gets the metadata property's value.
     *
     * @return The metadata property's value
     */
    public Value getValue() {
        return myValue;
    }

    /**
     * Sets the label for the metadata property.
     *
     * @param aLabel A label
     * @return This metadata property
     */
    public Metadata setLabel(final Label aLabel) {
        Objects.requireNonNull(aLabel, LOGGER.getMessage(MessageCodes.JPA_002));
        myLabel = aLabel;

        return this;
    }

    /**
     * Sets the label for the metadata property.
     *
     * @param aLabel A label
     * @return This metadata property
     */
    public Metadata setLabel(final String aLabel) {
        return setLabel(new Label(aLabel));
    }

    /**
     * Sets the metadata property's value.
     *
     * @param aValue A value
     * @return This metadata property
     */
    public Metadata setValue(final String aValue) {
        return setValue(new Value(aValue));
    }

    /**
     * Sets the metadata property's value.
     *
     * @param aValue A value
     * @return This metadata property
     */
    public Metadata setValue(final Value aValue) {
        Objects.requireNonNull(aValue, LOGGER.getMessage(MessageCodes.JPA_022));
        myValue = aValue;

        return this;
    }

    /**
     * Gets a string representation of the metadata.
     *
     * @return A string representation of the metadata
     */
    @Override
    public String toString() {
        return myLabel + ":" + myValue;
    }
}
