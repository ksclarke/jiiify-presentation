
package info.freelibrary.iiif.presentation.v3.services;

import java.util.Optional;

import info.freelibrary.iiif.presentation.v3.properties.Label;

/**
 * A generic service class for other service implementations.
 */
public final class OtherService3 extends AbstractOtherService<OtherService3> implements OtherService {

    /** The service's label, a language map in version 3. */
    private Label myLabel;

    /**
     * Creates a new unspecified service from the supplied ID.
     *
     * @param aID A service ID
     */
    public OtherService3(final String aID) {
        super(aID, null);
    }

    /**
     * Creates a new unspecified service from the supplied ID and profile.
     *
     * @param aID A service ID
     * @param aProfile An other service profile
     */
    public OtherService3(final String aID, final OtherService.Profile aProfile) {
        super(aID, null, aProfile);
    }

    /**
     * Creates a new unspecified service from the supplied ID and type.
     *
     * @param aID A service ID
     * @param aType A service type
     */
    public OtherService3(final String aID, final String aType) {
        super(aID, aType);
    }

    /**
     * Creates a new service from the supplied ID, type, and profile.
     *
     * @param aID A service ID
     * @param aType A service type
     * @param aProfile A service profile
     */
    public OtherService3(final String aID, final String aType, final OtherService.Profile aProfile) {
        super(aID, aType, aProfile);
    }

    /**
     * Creates a new service from the supplied service.
     *
     * @param aService A service
     */
    public OtherService3(final OtherService3 aService) {
        super();
        aService.copyTo(this);

        if (aService.myLabel != null) {
            myLabel = aService.myLabel.copy();
        }
    }

    /**
     * Creates a copy of this service.
     *
     * @return A copy of this service
     */
    @Override
    public OtherService3 copy() {
        return new OtherService3(this);
    }

    /**
     * Gets the service's label, if it has one.
     *
     * @return The service's label, a language map in version 3, or an empty optional if it hasn't been set
     */
    public Optional<Label> getLabel() {
        return Optional.ofNullable(myLabel);
    }

    /**
     * Sets the service's label.
     *
     * @param aLabel A label, or {@code null} to remove it
     * @return This service
     */
    public OtherService3 setLabel(final Label aLabel) {
        myLabel = aLabel;
        return this;
    }
}
