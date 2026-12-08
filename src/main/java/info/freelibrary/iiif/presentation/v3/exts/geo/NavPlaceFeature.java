
package info.freelibrary.iiif.presentation.v3.exts.geo;

import java.util.Optional;

import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;

/**
 * A spatially bounded thing.
 */
public class NavPlaceFeature {

    /** The NavPlaceFeature's logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(NavPlaceFeature.class, MessageCodes.BUNDLE);

    /** A bounding box for the navPlace feature. */
    private BoundingBox myBoundingBox;

    /** A geometry for the navPlace feature. */
    private Geometry myGeometry;

    /** The navPlace feature ID. */
    private String myID;

    /** A set of navPlace feature properties. */
    private Properties myProperties;

    /**
     * Creates a new navPlace feature.
     */
    public NavPlaceFeature() {
        // This is intentionally left empty.
    }

    /**
     * Creates a new navPlace feature from the supplied ID.
     *
     * @param aID A feature ID
     */
    public NavPlaceFeature(final String aID) {
        myID = UriUtils.checkID(aID, true);
    }

    /**
     * Gets the navPlace's bounding box.
     *
     * @return An optional bounding box
     */
    public Optional<BoundingBox> getBoundingBox() {
        return Optional.ofNullable(myBoundingBox);
    }

    /**
     * Gets the navPlace's geometry.
     *
     * @return The navPlace's geometry
     */
    public Geometry getGeometry() {
        return myGeometry;
    }

    /**
     * Gets the navPlace feature ID.
     *
     * @return The navPlace feature ID
     */
    public Optional<String> getID() {
        return Optional.ofNullable(myID);
    }

    /**
     * Gets the list of properties associated with this navPlace feature.
     *
     * @return A list of navPlace feature properties
     */
    public Properties getProperties() {
        if (myProperties == null) {
            myProperties = new Properties();
        }

        return myProperties;
    }

    /**
     * Gets the NavPlaceFeature's type.
     *
     * @return The feature's type
     */
    public String getType() {
        return JsonKeys.FEATURE;
    }

    /**
     * Sets the navPlace's bounding box.
     *
     * @param aBoundingBox A bounding box
     * @return This feature
     */
    public NavPlaceFeature setBoundingBox(final BoundingBox aBoundingBox) {
        myBoundingBox = aBoundingBox;
        return this;
    }

    /**
     * Sets the navPlace's geometry.
     *
     * @param aGeometry A geometry
     * @return This feature
     */
    public NavPlaceFeature setGeometry(final Geometry aGeometry) {
        myGeometry = aGeometry;
        return this;
    }

    /**
     * Sets the navPlace feature ID.
     *
     * @param aID A feature ID
     * @return This feature
     */
    public NavPlaceFeature setID(final String aID) {
        myID = aID;
        return this;
    }

    /**
     * Sets the navPlace properties.
     *
     * @param aProperties A {@code LinkedHashSet} of properties
     * @return This feature
     */
    public NavPlaceFeature setProperties(final Properties aProperties) {
        myProperties = aProperties;
        return this;
    }
}
