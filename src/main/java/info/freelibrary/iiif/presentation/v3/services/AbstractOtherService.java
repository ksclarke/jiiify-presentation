
package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.util.warnings.JDK;

import java.util.Objects;
import java.util.Optional;

/**
 * An abstract class for other services.
 *
 * @param <T> The type of other service
 */
abstract class AbstractOtherService<T extends AbstractOtherService<T>> extends AbstractService<T> {

    /** This service's format. */
    private MediaType myFormat;

    /**
     * Creates an empty service, for a subclass to fill in (e.g., when copying).
     */
    protected AbstractOtherService() {
        super();
    }

    /**
     * Creates a new unspecified service from the supplied ID and type.
     *
     * @param aID A service ID
     * @param aType A service type
     */
    protected AbstractOtherService(final String aID, final String aType) {
        super(aID, aType);
    }

    /**
     * Creates a new unspecified service from the supplied ID, type, and profile.
     *
     * @param aID A service ID
     * @param aType A service type
     * @param aProfile A service profile
     */
    protected AbstractOtherService(final String aID, final String aType, final OtherService.Profile aProfile) {
        super(aID, aType, aProfile);
    }

    /**
     * Gets the other service's media-type.
     *
     * @return The service's media-type
     */
    public Optional<MediaType> getFormat() {
        return Optional.ofNullable(myFormat);
    }

    /**
     * Sets the other service's format from the supplied media-type.
     *
     * @param aFormat A format
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setFormat(final MediaType aFormat) {
        myFormat = Objects.requireNonNull(aFormat);
        return (T) this;
    }

    /**
     * Copies the values of this other service to the supplied other service.
     *
     * @param aService The other service to copy to
     */
    protected void copyTo(final AbstractOtherService<T> aService) {
        super.copyTo(aService);
        aService.myFormat = myFormat;
    }

    /**
     * Sets the service type.
     *
     * @param aType A service type
     * @return This service
     */
    @Override
    public T setType(final String aType) {
        return super.setType(aType);
    }
}
