package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.AuthCookieService;
import info.freelibrary.iiif.presentation.v3.services.ClickthroughCookieService1;
import info.freelibrary.iiif.presentation.v3.services.ExternalCookieService1;
import info.freelibrary.iiif.presentation.v3.services.KioskCookieService1;
import info.freelibrary.iiif.presentation.v3.services.LoginCookieService1;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Reads the Auth 1 cookie services from their trees. The other services are read by {@link OtherServiceReader}.
 */
final class CookieServiceReader {

    /** The properties of an external or kiosk cookie service. */
    private static final Set<String> COOKIE = Set.of(JsonKeys.CONTEXT, JsonKeys.ID, JsonKeys.V2_ID, JsonKeys.TYPE,
            JsonKeys.V2_TYPE, JsonKeys.PROFILE, JsonKeys.SERVICE, JsonKeys.FAILURE_HEADER,
            JsonKeys.FAILURE_DESCRIPTION);

    /** The properties of a login or clickthrough cookie service. */
    private static final Set<String> USER_MEDIATED = Set.of(JsonKeys.CONTEXT, JsonKeys.ID, JsonKeys.V2_ID,
            JsonKeys.TYPE, JsonKeys.V2_TYPE, JsonKeys.PROFILE, JsonKeys.SERVICE, JsonKeys.FAILURE_HEADER,
            JsonKeys.FAILURE_DESCRIPTION, JsonKeys.LABEL, JsonKeys.HEADER, JsonKeys.DESCRIPTION,
            JsonKeys.CONFIRM_LABEL);

    /**
     * Prevents instantiation of this utility class.
     */
    private CookieServiceReader() {
        // This is intentionally left empty
    }

    /**
     * Reads an auth cookie service, warning about the properties it doesn't support, and reads its nested services.
     *
     * @param aNode A service tree
     * @param aProfile The cookie profile
     * @param aID The service ID, if any
     * @return The cookie service
     * @throws IllegalArgumentException If a required field is missing
     */
    static Service read(final JsonTree aNode, final AuthCookieService.Profile aProfile, final Optional<String> aID) {
        final boolean userMediated = aProfile == AuthCookieService.Profile.LOGIN
                || aProfile == AuthCookieService.Profile.CLICKTHROUGH;

        return OtherServiceReader.finish(aNode, build(aNode, aProfile, aID), userMediated ? USER_MEDIATED : COOKIE);
    }

    /**
     * Builds an auth cookie service for the login, clickthrough, external or kiosk pattern.
     *
     * @param aNode A service tree
     * @param aProfile The cookie profile
     * @param aID The service ID, if any
     * @return The cookie service
     * @throws IllegalArgumentException If a required field is missing
     */
    private static Service build(final JsonTree aNode, final AuthCookieService.Profile aProfile,
            final Optional<String> aID) {
        switch (aProfile) {
            case LOGIN:
                final LoginCookieService1 login = new LoginCookieService1(OtherServiceReader.requireID(aID),
                        OtherServiceReader.requireText(aNode, JsonKeys.LABEL));

                applyUserMediated(aNode, login::setConfirmLabel, login::setHeader, login::setDescription);
                applyFailure(aNode, login::setFailureHeader, login::setFailureDescription);

                return login;
            case CLICKTHROUGH:
                final ClickthroughCookieService1 clickthrough = new ClickthroughCookieService1(
                        OtherServiceReader.requireID(aID), OtherServiceReader.requireText(aNode, JsonKeys.LABEL));

                applyUserMediated(aNode, clickthrough::setConfirmLabel, clickthrough::setHeader,
                        clickthrough::setDescription);
                applyFailure(aNode, clickthrough::setFailureHeader, clickthrough::setFailureDescription);

                return clickthrough;
            case EXTERNAL:
                final ExternalCookieService1 external = new ExternalCookieService1();

                // An external cookie service's ID is optional
                aID.ifPresent(external::setID);
                applyFailure(aNode, external::setFailureHeader, external::setFailureDescription);

                return external;
            default:
                final KioskCookieService1 kiosk = new KioskCookieService1(OtherServiceReader.requireID(aID));

                applyFailure(aNode, kiosk::setFailureHeader, kiosk::setFailureDescription);

                return kiosk;
        }
    }

    /**
     * Applies the confirmation label, header and description of a user-mediated cookie service.
     *
     * @param aNode A service tree
     * @param aConfirmLabel The confirmation label setter
     * @param aHeader The header setter
     * @param aDescription The description setter
     */
    private static void applyUserMediated(final JsonTree aNode, final Consumer<String> aConfirmLabel,
            final Consumer<String> aHeader, final Consumer<String> aDescription) {
        OtherServiceReader.setIfPresent(aNode, JsonKeys.CONFIRM_LABEL, aConfirmLabel);
        OtherServiceReader.setIfPresent(aNode, JsonKeys.HEADER, aHeader);
        OtherServiceReader.setIfPresent(aNode, JsonKeys.DESCRIPTION, aDescription);
    }

    /**
     * Applies the failure header and description of a cookie service.
     *
     * @param aNode A service tree
     * @param aFailureHeader The failure header setter
     * @param aFailureDescription The failure description setter
     */
    private static void applyFailure(final JsonTree aNode, final Consumer<String> aFailureHeader,
            final Consumer<String> aFailureDescription) {
        OtherServiceReader.setIfPresent(aNode, JsonKeys.FAILURE_HEADER, aFailureHeader);
        OtherServiceReader.setIfPresent(aNode, JsonKeys.FAILURE_DESCRIPTION, aFailureDescription);
    }
}
