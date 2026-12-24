
package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.util.warnings.JDK;

import java.util.Optional;

/**
 * A user mediated type of cookie service.
 */
abstract class AbstractUserMediatedService<T extends AbstractUserMediatedService<T>> extends AbstractCookieService<T> {

    /** The label used for confirming the service. */
    private String myConfirmLabel;

    /** The service's description. */
    private String myDescription;

    /** The header for the service's description. */
    private String myHeader;

    /** The label for this service. */
    private String myLabel;

    /**
     * Creates a new service with the supplied service profile.
     *
     * @param aProfile A service profile
     * @param aID A service ID
     * @param aLabel A service label
     */
    protected AbstractUserMediatedService(final AuthCookieService.Profile aProfile, final String aID,
            final String aLabel) {
        super(aProfile, aID);
        myLabel = aLabel;
    }

    /**
     * Gets the service confirmation label.
     *
     * @return The service confirmation label, or an empty optional if it hasn't been set
     */
    public Optional<String> getConfirmLabel() {
        return Optional.ofNullable(myConfirmLabel);
    }

    /**
     * Gets the description for the service.
     *
     * @return The description for the service, or an empty optional if it hasn't been set
     */
    public Optional<String> getDescription() {
        return Optional.ofNullable(myDescription);
    }

    /**
     * Gets the description header for the service.
     *
     * @return The description header for the service, or an empty optional if it hasn't been set
     */
    public Optional<String> getHeader() {
        return Optional.ofNullable(myHeader);
    }

    /**
     * Gets the service label.
     *
     * @return The label of the service
     */
    public String getLabel() {
        return myLabel;
    }

    /**
     * Gets the service confirmation label.
     *
     * @param aLabel A confirmation label
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setConfirmLabel(final String aLabel) {
        myConfirmLabel = aLabel;
        return (T) this;
    }

    /**
     * Sets the service description.
     *
     * @param aDescription A service description
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setDescription(final String aDescription) {
        myDescription = aDescription;
        return (T) this;
    }

    /**
     * Sets the service header.
     *
     * @param aHeader A service header
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setHeader(final String aHeader) {
        myHeader = aHeader;
        return (T) this;
    }

    /**
     * Sets the service label.
     *
     * @param aLabel A service label
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setLabel(final String aLabel) {
        myLabel = aLabel;
        return (T) this;
    }

    /**
     * Copies the values of this user-mediated service to the supplied user-mediated service.
     *
     * @param aService The user mediated service to copy to
     */
    protected void copyTo(final AbstractUserMediatedService<T> aService) {
        super.copyTo(aService);

        aService.myConfirmLabel = myConfirmLabel;
        aService.myDescription = myDescription;
        aService.myHeader = myHeader;
        aService.myLabel = myLabel;
    }
}
