
package info.freelibrary.iiif.presentation.v3.properties;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * An organization or person that contributed to providing the content of the resource.
 */
public class Provider {

    /** The provider's homepages. */
    private List<Homepage> myHomepages;

    /** The provider's ID. */
    private String myID;

    /** The provider's label. */
    private Label myLabel;

    /** The provider's logos. */
    private List<ImageContent> myLogos;

    /** The provider's seeAlso references. */
    private List<SeeAlso> mySeeAlsoRefs;

    /**
     * Creates a new resource provider from the supplied ID and label.
     *
     * @param aID An ID
     * @param aLabel A label
     */
    public Provider(final String aID, final Label aLabel) {
        myID = UriUtils.checkID(aID, false);
        myLabel = Objects.requireNonNull(aLabel);
    }

    /**
     * Creates a new resource provider from the supplied ID and label.
     *
     * @param aID An ID
     * @param aLabel A label
     * @param aHomepage A homepage
     * @param aLogo A logo
     */
    public Provider(final String aID, final Label aLabel, final Homepage aHomepage, final ImageContent aLogo) {
        this(aID, aLabel);

        getLogos().add(Objects.requireNonNull(aLogo));
        getHomepages().add(Objects.requireNonNull(aHomepage));
    }

    /**
     * Creates a new, empty provider, for its copy constructor to fill in.
     */
    private Provider() {
        // This is intentionally empty
    }

    /**
     * Creates a new resource provider from the supplied provider.
     *
     * @param aProvider A provider
     */
    public Provider(final Provider aProvider) {
        this();

        if (aProvider.myID != null) {
            myID = aProvider.myID;
        }

        if (aProvider.myLabel != null) {
            myLabel = aProvider.myLabel.copy();
        }

        if (aProvider.myHomepages != null) {
            myHomepages = aProvider.myHomepages.stream().map(Homepage::new).collect(Collectors.toList());
        }

        if (aProvider.myLogos != null) {
            myLogos = aProvider.myLogos.stream().map(ImageContent::copy).collect(Collectors.toList());
        }

        if (aProvider.mySeeAlsoRefs != null) {
            mySeeAlsoRefs = aProvider.mySeeAlsoRefs.stream().map(SeeAlso::copy).collect(Collectors.toList());
        }
    }

    /**
     * Creates a copy of this provider.
     *
     * @return A copy of this provider
     */
    public Provider copy() {
        return new Provider(this);
    }

    /**
     * Tests whether the supplied object equals this provider.
     *
     * @return True if the objects are equal; else, false
     */
    @Override
    public boolean equals(final Object aObject) {
        final Provider other;

        if (this == aObject) {
            return true;
        }

        if (aObject == null || getClass() != aObject.getClass()) {
            return false;
        }

        other = (Provider) aObject;

        return Objects.equals(myID, other.myID) && Objects.equals(myLabel, other.myLabel) &&
                Objects.equals(myHomepages, other.myHomepages) && Objects.equals(myLogos, other.myLogos) &&
                Objects.equals(mySeeAlsoRefs, other.mySeeAlsoRefs);
    }

    /**
     * Gets a list of provider homepages, initializing the list if this hasn't been done already.
     *
     * @return The provider's homepages
     */
    public final List<Homepage> getHomepages() {
        if (myHomepages == null) {
            myHomepages = new ArrayList<>();
        }

        return myHomepages;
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
     * Gets a descriptive label.
     *
     * @return A descriptive label
     */
    public Label getLabel() {
        return myLabel;
    }

    /**
     * Gets a list of provider logos, initializing the list if this hasn't been done already.
     *
     * @return The provider's logos
     */
    public final List<ImageContent> getLogos() {
        if (myLogos == null) {
            myLogos = new ArrayList<>();
        }

        return myLogos;
    }

    /**
     * Gets see also reference(s).
     *
     * @return The see also reference(s)
     */
    public List<SeeAlso> getSeeAlsoRefs() {
        if (mySeeAlsoRefs == null) {
            mySeeAlsoRefs = new ArrayList<>();
        }

        return mySeeAlsoRefs;
    }

    /**
     * Gets the provider type.
     *
     * @return The provider type
     */
    public String getType() {
        return ResourceTypes.AGENT;
    }

    /**
     * Gets the hash code for the provider.
     *
     * @return The provider's hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(myID, myLabel, myHomepages, myLogos, mySeeAlsoRefs);
    }

    /**
     * Sets the provider homepages.
     *
     * @param aHomepageArray An array of homepages
     * @return The provider
     */
    public Provider setHomepages(final Homepage... aHomepageArray) {
        return setHomepages(Arrays.asList(aHomepageArray));
    }

    /**
     * Sets the provider homepages.
     *
     * @param aHomepageList An array of homepages
     * @return The provider
     */
    public Provider setHomepages(final List<Homepage> aHomepageList) {
        final List<Homepage> homepages = getHomepages();

        Objects.requireNonNull(aHomepageList);
        homepages.clear();
        homepages.addAll(aHomepageList);

        return this;
    }

    /**
     * Sets the ID.
     *
     * @param aID An ID
     * @return The provider
     */
    public Provider setID(final String aID) {
        myID = UriUtils.checkID(aID, false);
        return this;
    }

    /**
     * Sets the descriptive label.
     *
     * @param aLabel A descriptive label
     * @return The provider
     */
    public Provider setLabel(final Label aLabel) {
        myLabel = Objects.requireNonNull(aLabel);
        return this;
    }

    /**
     * Sets the provider logos.
     *
     * @param aLogoArray An array of logos
     * @return The provider
     */
    public final Provider setLogos(final ImageContent... aLogoArray) {
        return setLogos(Arrays.asList(aLogoArray));
    }

    /**
     * Sets the provider logo(s).
     *
     * @param aLogoList An array of logos
     * @return The provider
     */
    public Provider setLogos(final List<ImageContent> aLogoList) {
        final List<ImageContent> logos = getLogos();

        Objects.requireNonNull(aLogoList);
        logos.clear();
        logos.addAll(aLogoList);

        return this;
    }

    /**
     * Sets the provider's see also references.
     *
     * @param aSeeAlsoList A list of see also references
     * @return The provider
     */
    public Provider setSeeAlsoRefs(final List<SeeAlso> aSeeAlsoList) {
        getSeeAlsoRefs().addAll(aSeeAlsoList);
        return this;
    }

    /**
     * Sets the provider's see also references.
     *
     * @param aSeeAlsoArray An array of see also references
     * @return The provider
     */
    public Provider setSeeAlsoRefs(final SeeAlso... aSeeAlsoArray) {
        Collections.addAll(getSeeAlsoRefs(), aSeeAlsoArray);
        return this;
    }

    /**
     * Gets a JSON string representation of the provider.
     *
     * @return A JSON string representation of this provider
     */
    @Override
    public String toString() {
        return IIIFJsonb.standard().toJsonPretty(this);
    }
}
