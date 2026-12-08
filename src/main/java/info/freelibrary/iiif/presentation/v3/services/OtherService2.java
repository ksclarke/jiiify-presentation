
package info.freelibrary.iiif.presentation.v3.services;

/**
 * A generic service class for older service implementations that use @id and @type.
 */
public final class OtherService2 extends AbstractOtherService<OtherService2> implements OtherService {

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
        super(aService.getID().orElseThrow(), aService.getType().orElseGet(null),
                (OtherService.Profile) aService.getProfile().orElseThrow());
        aService.copyTo(this);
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
}
