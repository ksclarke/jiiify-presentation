package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.AuthCookieService;
import info.freelibrary.iiif.presentation.v3.services.AuthTokenService1;
import info.freelibrary.iiif.presentation.v3.services.ClickthroughCookieService1;
import info.freelibrary.iiif.presentation.v3.services.ExternalCookieService1;
import info.freelibrary.iiif.presentation.v3.services.GeoJsonService;
import info.freelibrary.iiif.presentation.v3.services.KioskCookieService1;
import info.freelibrary.iiif.presentation.v3.services.LoginCookieService1;
import info.freelibrary.iiif.presentation.v3.services.OtherService;
import info.freelibrary.iiif.presentation.v3.services.OtherService2;
import info.freelibrary.iiif.presentation.v3.services.OtherService3;
import info.freelibrary.iiif.presentation.v3.services.PhysicalDimsService;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.StringUtils;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Builds the services other than image services from their trees. The concrete service classes are used through their
 * public constructors and setters only.
 */
final class OtherServiceReader {

    /** The message for a service that is missing its ID. */
    private static final String ID_REQUIRED = "A service requires an ID";

    /** The message for a service that is missing a required field. */
    private static final String FIELD_REQUIRED = "A service requires the field: ";

    /**
     * Prevents instantiation of this utility class.
     */
    private OtherServiceReader() {
        // This is intentionally left empty
    }

    /**
     * Builds a service that isn't an image service.
     *
     * @param aNode A service tree
     * @return The service
     * @throws IllegalArgumentException If a required field is missing
     */
    static Service read(final JsonTree aNode) {
        if (aNode.isTextual()) {
            return new OtherService3(aNode.asText());
        }

        final Optional<String> profile = profileLabel(aNode);
        final Optional<String> id = idOf(aNode);

        if (profile.isPresent()) {
            final Optional<AuthCookieService.Profile> cookie = AuthCookieService.Profile.fromLabel(profile.get());

            if (cookie.isPresent()) {
                return withServices(aNode, readCookieService(aNode, cookie.get(), id));
            }

            if (AuthTokenService1.Profile.fromLabel(profile.get()).isPresent()) {
                return withServices(aNode, new AuthTokenService1(requireID(id)));
            }

            if (PhysicalDimsService.Profile.fromLabel(profile.get()).isPresent()) {
                return withServices(aNode, readPhysicalDims(aNode, id));
            }
        }

        if (GeoJsonService.CONTEXT.equals(aNode.path(JsonKeys.CONTEXT).asText())) {
            final GeoJsonService service = new GeoJsonService(requireID(id));

            setIfPresent(aNode, JsonKeys.TYPE, service::setType);

            return withServices(aNode, service);
        }

        return withServices(aNode, readOtherService(aNode, requireID(id), profile));
    }

    /**
     * Reads any nested services into a service that has been built.
     *
     * @param aNode A service tree
     * @param aService The service
     * @return The same service, with its nested services
     */
    private static Service withServices(final JsonTree aNode, final Service aService) {
        ServiceAdapter.applyServices(aNode, aService);

        return aService;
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
    private static Service readCookieService(final JsonTree aNode, final AuthCookieService.Profile aProfile,
            final Optional<String> aID) {
        switch (aProfile) {
            case LOGIN:
                final LoginCookieService1 login = new LoginCookieService1(requireID(aID), requireText(aNode,
                        JsonKeys.LABEL));

                applyUserMediated(aNode, login::setConfirmLabel, login::setHeader, login::setDescription);
                applyFailure(aNode, login::setFailureHeader, login::setFailureDescription);

                return login;
            case CLICKTHROUGH:
                final ClickthroughCookieService1 clickthrough = new ClickthroughCookieService1(requireID(aID),
                        requireText(aNode, JsonKeys.LABEL));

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
                final KioskCookieService1 kiosk = new KioskCookieService1(requireID(aID));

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
        setIfPresent(aNode, JsonKeys.CONFIRM_LABEL, aConfirmLabel);
        setIfPresent(aNode, JsonKeys.HEADER, aHeader);
        setIfPresent(aNode, JsonKeys.DESCRIPTION, aDescription);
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
        setIfPresent(aNode, JsonKeys.FAILURE_HEADER, aFailureHeader);
        setIfPresent(aNode, JsonKeys.FAILURE_DESCRIPTION, aFailureDescription);
    }

    /**
     * Builds a physical dimensions service, which needs a scale and units. The service's context is fixed, so any
     * context in the input is ignored.
     *
     * @param aNode A service tree
     * @param aID The service ID, if any
     * @return The physical dimensions service
     * @throws IllegalArgumentException If the scale or units are missing
     */
    private static Service readPhysicalDims(final JsonTree aNode, final Optional<String> aID) {
        final JsonTree scale = aNode.get(JsonKeys.PHYSICAL_SCALE);
        final String units = text(aNode, JsonKeys.PHYSICAL_UNITS);

        if (scale == null || units == null) {
            throw new IllegalArgumentException(FIELD_REQUIRED + JsonKeys.PHYSICAL_SCALE + " and "
                    + JsonKeys.PHYSICAL_UNITS);
        }

        return aID.isPresent() ? new PhysicalDimsService(aID.get(), scale.asDouble(), units)
                : new PhysicalDimsService(scale.asDouble(), units);
    }

    /**
     * Builds an other service, which is either a version 2 or a version 3 service.
     *
     * @param aNode A service tree
     * @param aID The service ID
     * @param aProfile The profile label, if any
     * @return The other service
     */
    private static Service readOtherService(final JsonTree aNode, final String aID, final Optional<String> aProfile) {
        final String v3Type = text(aNode, JsonKeys.TYPE);
        final String v2Type = text(aNode, JsonKeys.V2_TYPE);
        final OtherService service;

        if (v3Type != null) {
            service = aProfile.isPresent() ? new OtherService3(aID, v3Type, new OtherService3.Profile(aProfile.get()))
                    : new OtherService3(aID, v3Type);
        } else if (v2Type != null) {
            service = aProfile.isPresent() ? new OtherService2(aID, v2Type, new OtherService2.Profile(aProfile.get()))
                    : new OtherService2(aID, v2Type);
        } else if (aProfile.isPresent()) {
            service = new OtherService2(aID, new OtherService2.Profile(aProfile.get()));
        } else {
            service = new OtherService2(aID);
        }

        final String format = text(aNode, JsonKeys.FORMAT);

        if (format != null) {
            service.setFormat(MediaTypeAdapter.parse(format));
        }

        return service;
    }

    /**
     * Gets the first profile label from a service tree, which may be a single value or an array.
     *
     * @param aNode A service tree
     * @return The profile label, if there is one
     */
    private static Optional<String> profileLabel(final JsonTree aNode) {
        final JsonTree profile = aNode.get(JsonKeys.PROFILE);

        if (profile == null) {
            return Optional.empty();
        }

        final JsonTree first = profile.isArray() ? profile.get(0) : profile;

        // An empty profile is treated as no profile
        return first == null ? Optional.empty()
                : Optional.ofNullable(first.asText(null)).filter(label -> !label.isEmpty());
    }

    /**
     * Gets the ID of a service tree, which may use the version 3 or the version 2 key.
     *
     * @param aNode A service tree
     * @return The ID, if there is one
     */
    private static Optional<String> idOf(final JsonTree aNode) {
        final String id = text(aNode, JsonKeys.ID);

        return Optional.ofNullable(id != null ? id : text(aNode, JsonKeys.V2_ID));
    }

    /**
     * Requires an ID.
     *
     * @param aID An optional ID
     * @return The ID
     * @throws IllegalArgumentException If there is no ID
     */
    private static String requireID(final Optional<String> aID) {
        return aID.orElseThrow(() -> new IllegalArgumentException(ID_REQUIRED));
    }

    /**
     * Gets a required text field.
     *
     * @param aNode A service tree
     * @param aKey The field name
     * @return The trimmed text of the field
     * @throws IllegalArgumentException If the field is missing or blank
     */
    private static String requireText(final JsonTree aNode, final String aKey) {
        final String value = text(aNode, aKey);

        if (value == null) {
            throw new IllegalArgumentException(FIELD_REQUIRED + aKey);
        }

        return value;
    }

    /**
     * Passes a trimmed text field to a setter, if the field is present and not blank.
     *
     * @param aNode A service tree
     * @param aKey The field name
     * @param aSetter The setter to pass the text to
     */
    private static void setIfPresent(final JsonTree aNode, final String aKey, final Consumer<String> aSetter) {
        final String value = text(aNode, aKey);

        if (value != null) {
            aSetter.accept(value);
        }
    }

    /**
     * Gets a trimmed text field, or {@code null} if it is missing or blank.
     *
     * @param aNode A service tree
     * @param aKey The field name
     * @return The trimmed text, or {@code null}
     */
    private static String text(final JsonTree aNode, final String aKey) {
        final JsonTree value = aNode.get(aKey);

        return value == null ? null : StringUtils.trimToNull(value.asText(null));
    }
}
