package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.properties.I18n;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.services.AuthCookieService;
import info.freelibrary.iiif.presentation.v3.services.AuthTokenService1;
import info.freelibrary.iiif.presentation.v3.services.GeoJsonService;
import info.freelibrary.iiif.presentation.v3.services.OtherService;
import info.freelibrary.iiif.presentation.v3.services.OtherService2;
import info.freelibrary.iiif.presentation.v3.services.OtherService3;
import info.freelibrary.iiif.presentation.v3.services.PhysicalDimsService;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Builds the services other than image services from their trees. The concrete service classes are used through their
 * public constructors and setters only.
 */
final class OtherServiceReader {

    /** The properties of an auth token service. */
    private static final Set<String> TOKEN = Set.of(JsonKeys.ID, JsonKeys.V2_ID, JsonKeys.TYPE, JsonKeys.V2_TYPE,
            JsonKeys.PROFILE, JsonKeys.SERVICE);

    /** The properties of a physical dimensions service. */
    private static final Set<String> PHYSICAL_DIMS = Set.of(JsonKeys.CONTEXT, JsonKeys.ID, JsonKeys.V2_ID,
            JsonKeys.PROFILE, JsonKeys.SERVICE, JsonKeys.PHYSICAL_SCALE, JsonKeys.PHYSICAL_UNITS);

    /** The properties of a GeoJSON service. */
    private static final Set<String> GEO_JSON = Set.of(JsonKeys.CONTEXT, JsonKeys.ID, JsonKeys.V2_ID,
            JsonKeys.TYPE, JsonKeys.SERVICE);

    /** The properties of any other service. */
    private static final Set<String> OTHER = Set.of(JsonKeys.ID, JsonKeys.V2_ID, JsonKeys.TYPE, JsonKeys.V2_TYPE,
            JsonKeys.PROFILE, JsonKeys.SERVICE, JsonKeys.FORMAT, JsonKeys.LABEL);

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
                return CookieServiceReader.read(aNode, cookie.get(), id);
            }

            if (AuthTokenService1.Profile.fromLabel(profile.get()).isPresent()) {
                return finish(aNode, new AuthTokenService1(requireID(id)), TOKEN);
            }

            if (PhysicalDimsService.Profile.fromLabel(profile.get()).isPresent()) {
                return finish(aNode, readPhysicalDims(aNode, id), PHYSICAL_DIMS);
            }
        }

        if (GeoJsonService.CONTEXT.equals(aNode.path(JsonKeys.CONTEXT).asText())) {
            final GeoJsonService service = new GeoJsonService(requireID(id));

            setIfPresent(aNode, JsonKeys.TYPE, service::setType);

            return finish(aNode, service, GEO_JSON);
        }

        return finish(aNode, readOtherService(aNode, requireID(id), profile), OTHER);
    }

    /**
     * Finishes a service that has been built: warns about the properties it doesn't support, which are dropped, and
     * reads its nested services.
     *
     * @param aNode A service tree
     * @param aService The service
     * @param aSupported The properties the service supports
     * @return The same service, with its nested services
     */
    static Service finish(final JsonTree aNode, final Service aService, final Set<String> aSupported) {
        UnsupportedProperties.check(aNode, aService.getClass(), aSupported);
        ServiceAdapter.applyServices(aNode, aService);

        return aService;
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

        applyLabel(aNode, service);

        return service;
    }

    /**
     * Applies the label of another service: a plain string in version 2 and a language map in version 3. A label of
     * the other kind is warned about and dropped.
     *
     * @param aNode A service tree
     * @param aService The other service
     */
    private static void applyLabel(final JsonTree aNode, final OtherService aService) {
        final JsonTree label = aNode.get(JsonKeys.LABEL);

        if (label == null) {
            return;
        }

        final List<I18n> i18ns = label.isObject() ? I18nCodec.fromTree(label) : List.of();

        if (aService instanceof final OtherService2 v2 && label.isTextual()) {
            v2.setLabel(label.asText());
        } else if (aService instanceof final OtherService3 v3 && !i18ns.isEmpty()) {
            v3.setLabel(new Label(i18ns));
        } else {
            UnsupportedProperties.value(aService.getClass(), JsonKeys.LABEL, label.toString());
        }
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
    static String requireID(final Optional<String> aID) {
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
    static String requireText(final JsonTree aNode, final String aKey) {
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
    static void setIfPresent(final JsonTree aNode, final String aKey, final Consumer<String> aSetter) {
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
    static String text(final JsonTree aNode, final String aKey) {
        final JsonTree value = aNode.get(aKey);

        return value == null ? null : StringUtils.trimToNull(value.asText(null));
    }
}
