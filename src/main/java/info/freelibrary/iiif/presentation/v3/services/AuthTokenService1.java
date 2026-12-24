
package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import java.util.Optional;

/**
 * A version 1 authorization token service.
 */
public final class AuthTokenService1 extends AbstractService<AuthTokenService1> implements Service {

    /** The auth token service's logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthTokenService1.class, MessageCodes.BUNDLE);

    /**
     * Creates a new auth token service.
     *
     * @param aID A service ID
     */
    public AuthTokenService1(final String aID) {
        super(aID, AuthTokenService1.class.getSimpleName(), AuthTokenService1.Profile.TOKEN_SERVICE);
    }

    /**
     * Creates a new auth token service from an existing one.
     *
     * @param aService An auth token service
     */
    public AuthTokenService1(final AuthTokenService1 aService) {
        this(aService.getID().orElseThrow(() -> new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_111))));
        aService.copyTo(this);
    }

    @Override
    public AuthTokenService1 copy() {
        return new AuthTokenService1(this);
    }

    /**
     * The {@link AuthTokenService1} profile.
     */
    public enum Profile implements Service.Profile {

        /** The token service profile. */
        TOKEN_SERVICE("http://iiif.io/api/auth/1/token");

        /** The profile's label. */
        private final String myLabel;

        /**
         * Creates a new auth token service profile from the supplied label.
         *
         * @param aLabel An auth token service profile label
         */
        Profile(final String aLabel) {
            myLabel = aLabel;
        }

        /**
         * Creates an auth token service profile from the profile value's label.
         *
         * @param aLabel A profile value's label
         * @return An optional auth token service profile, if found; else, an empty optional
         */
        public static Optional<AuthTokenService1.Profile> fromLabel(final String aLabel) {
            return Profiles.fromLabel(AuthTokenService1.Profile.class, aLabel);
        }

        @Override
        public String label() {
            return myLabel;
        }

        @Override
        public String toString() {
            return myLabel;
        }
    }
}
