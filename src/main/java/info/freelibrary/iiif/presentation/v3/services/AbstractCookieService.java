
package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.warnings.JDK;

import java.util.Optional;

/**
 * A version 1 authentication cookie service.
 */
abstract class AbstractCookieService<T extends AbstractCookieService<T>> extends AbstractService<T> {

    /** Context for the abstract cookie service. */
    static final String CONTEXT = "http://iiif.io/api/auth/1/context.json";

    /** The auth cookie service type. */
    static final String TYPE = "AuthCookieService1";

    /** The abstract cookie service logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractCookieService.class, MessageCodes.BUNDLE);

    /** The service's failure description. */
    private String myFailureDescription;

    /** The failure header for the service's failure description. */
    private String myFailureHeader;

    /**
     * Creates a new cookie service from the supplied profile.
     *
     * @param aProfile An auth cookie service profile
     */
    protected AbstractCookieService(final AuthCookieService.Profile aProfile) {
        super(null, TYPE, aProfile);
    }

    /**
     * Creates a new cookie service from the supplied service profile.
     *
     * @param aProfile A service profile
     * @param aID A service ID
     */
    protected AbstractCookieService(final AuthCookieService.Profile aProfile, final String aID) {
        super(aID, TYPE, aProfile);
    }

    /**
     * Gets the cookie service's context.
     *
     * @return The cookie service's context
     */
    public String getContext() {
        return CONTEXT;
    }

    /**
     * Gets the failure description for the cookie service.
     *
     * @return The failure description for the cookie service
     */
    public Optional<String> getFailureDescription() {
        return Optional.ofNullable(myFailureDescription);
    }

    /**
     * Gets the failure description header for the cookie service.
     *
     * @return The failure description header for the cookie service
     */
    public Optional<String> getFailureHeader() {
        return Optional.ofNullable(myFailureHeader);
    }

    /**
     * Gets the cookie service ID.
     *
     * @return The ID as a URI
     */
    @Override
    public Optional<String> getID() {
        return super.getID();
    }

    /**
     * Gets the cookie service type.
     */
    @Override
    public Optional<String> getType() {
        return super.getType();
    }

    /**
     * Sets the failure description for the cookie service.
     *
     * @param aFailureDescription An cookie service failure description
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setFailureDescription(final String aFailureDescription) {
        myFailureDescription = aFailureDescription;
        return (T) this;
    }

    /**
     * Sets the failure description header for the cookie service.
     *
     * @param aFailureHeader A cookie service failure description header
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setFailureHeader(final String aFailureHeader) {
        myFailureHeader = aFailureHeader;
        return (T) this;
    }

    /**
     * Sets the cookie service ID.
     *
     * @param aID A cookie service ID
     * @return This cookie service
     */
    @Override
    public T setID(final String aID) {
        return super.setID(aID);
    }

    /**
     * Can be used to set service type; if an incorrect type is set it will return an IllegalArgumentException.
     *
     * @param aType A type of service
     * @return This service
     * @throws IllegalArgumentException If an incorrect type for the service class is set
     */
    @Override
    public T setType(final String aType) {
        final String type = AuthCookieService.class.getSimpleName();

        if (!type.equals(aType)) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_125, aType, type));
        }

        return super.setType(type);
    }

    /**
     * Copies the cookie service to another cookie service.
     *
     * @param aService A cookie service
     */
    protected void copyTo(final AbstractCookieService<T> aService) {
        aService.copyTo(this);

        aService.myFailureDescription = myFailureDescription;
        aService.myFailureHeader = myFailureHeader;
    }
}
