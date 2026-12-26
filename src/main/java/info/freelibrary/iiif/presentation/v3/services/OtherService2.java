
package info.freelibrary.iiif.presentation.v3.services;

import java.util.Optional;

/**
 * A generic service class for older service implementations that use @id and @type.
 */
public final class OtherService2 extends AbstractOtherService<OtherService2> implements OtherService {

    /** The service's label, a plain string in version 2. */
    private String myLabel;

    /**
     * Creates a new unspecified service from the supplied ID.
     *
     * @param aID A service ID
     */
    public OtherService2(final String aID) {
        super(aID, null);
    }

    /**
     * Creates a new unspecified service from the supplied ID and profile.
     *
     * @param aID A service ID
     * @param aProfile Another service profile
     */
    public OtherService2(final String aID, final OtherService.Profile aProfile) {
        super(aID, null, aProfile);
    }

    /**
     * Creates a new unspecified service from the supplied ID and type.
     *
     * @param aID A service ID
     * @param aType A service type
     */
    public OtherService2(final String aID, final String aType) {
        super(aID, aType);
    }

    /**
     * Creates a new unspecified service from the supplied ID, type, and profile.
     *
     * @param aID A service ID
     * @param aType A service type
     * @param aProfile A service profile
     */
    public OtherService2(final String aID, final String aType, final OtherService.Profile aProfile) {
        super(aID, aType, aProfile);
    }

    /**
     * Creates a new unspecified service from the supplied unspecified service.
     *
     * @param aService A service to copy
     */
    public OtherService2(final OtherService2 aService) {
        super();
        aService.copyTo(this);
        myLabel = aService.myLabel;
    }

    /**
     * Creates a copy of this service.
     *
     * @return A copy of this service
     */
    @Override
    public OtherService2 copy() {
        return new OtherService2(this);
    }

    /**
     * Gets the service's label, if it has one.
     *
     * @return The service's label, a plain string in version 2, or an empty optional if it hasn't been set
     */
    public Optional<String> getLabel() {
        return Optional.ofNullable(myLabel);
    }

    /**
     * Sets the service's label.
     *
     * @param aLabel A label, or {@code null} to remove it
     * @return This service
     */
    public OtherService2 setLabel(final String aLabel) {
        myLabel = aLabel;
        return this;
    }
}
