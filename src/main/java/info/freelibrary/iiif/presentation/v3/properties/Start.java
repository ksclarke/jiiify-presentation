
package info.freelibrary.iiif.presentation.v3.properties;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;

import java.util.Optional;

/**
 * A start represents a start canvas or Specific Resource with a canvas source. It may appear on a Manifest or a Range.
 */
public class Start {

    /**
     * The start ID.
     */
    private String myID;

    /**
     * The start selector.
     */
    private Selector mySelector;

    /**
     * The start source.
     */
    private String mySource;

    /**
     * Creates a canvas start from the supplied ID.
     *
     * @param aID A start ID
     */
    public Start(final String aID) {
        myID = UriUtils.checkID(aID, true);
    }

    /**
     * Creates a Specific Resource start from the supplied ID, a canvas source, and a selector.
     *
     * @param aID A start ID
     * @param aSource A source for the selector
     * @param aSelector A type of selector
     */
    public Start(final String aID, final String aSource, final Selector aSelector) {
        this(aID);

        mySource = UriUtils.checkID(aSource, true);
        mySelector = aSelector;
    }

    /**
     * Creates a Specific Resource start from the supplied start.
     *
     * @param aStart A start to copy
     */
    public Start(final Start aStart) {
        this(aStart.getID());

        aStart.getSource().ifPresent(source -> mySource = UriUtils.checkID(source, true));
        aStart.getSelector().ifPresent(selector -> mySelector = selector.copy());
    }

    /**
     * Creates a copy of this start.
     *
     * @return A copy of this start
     */
    public Start copy() {
        return new Start(this);
    }

    /**
     * Gets the ID for this start.
     *
     * @return This start's ID
     */
    public String getID() {
        return myID;
    }

    /**
     * Gets a selector.
     *
     * @return A selector
     */
    public Optional<Selector> getSelector() {
        return Optional.ofNullable(mySelector);
    }

    /**
     * Gets the start source.
     *
     * @return The start source
     */
    public Optional<String> getSource() {
        return Optional.ofNullable(mySource);
    }

    /**
     * Gets the type of SpecificResource.
     *
     * @return The start type
     */
    public String getType() {
        return mySource == null ? ResourceTypes.CANVAS : ResourceTypes.SPECIFIC_RESOURCE;
    }

    /**
     * Sets the start ID.
     *
     * @param aID A start ID
     * @return This start
     */
    public Start setID(final String aID) {
        myID = UriUtils.checkID(aID, true);
        return this;
    }

    /**
     * Sets the start source.
     *
     * @param aSource A source
     * @param aSelector A selector
     * @return The specific resource start
     */
    public Start setSpecificResource(final String aSource, final Selector aSelector) {
        mySource = UriUtils.checkID(aSource, true);
        mySelector = aSelector;
        return this;
    }
}
