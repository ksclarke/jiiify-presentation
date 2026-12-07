package info.freelibrary.iiif.presentation.v3.jsonb;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.AuthTokenService1;
import info.freelibrary.iiif.presentation.v3.services.ClickthroughCookieService1;
import info.freelibrary.iiif.presentation.v3.services.ExternalCookieService1;
import info.freelibrary.iiif.presentation.v3.services.GeoJsonService;
import info.freelibrary.iiif.presentation.v3.services.KioskCookieService1;
import info.freelibrary.iiif.presentation.v3.services.LoginCookieService1;
import info.freelibrary.iiif.presentation.v3.services.OtherService2;
import info.freelibrary.iiif.presentation.v3.services.OtherService3;
import info.freelibrary.iiif.presentation.v3.services.PhysicalDimsService;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonWriter;

import java.util.List;
import java.util.Optional;

/**
 * Writes the services other than image services. Each concrete public service class supplies its own public getters,
 * so the model needs no changes.
 */
final class OtherServiceWriter {

    /**
     * Prevents instantiation of this utility class.
     */
    private OtherServiceWriter() {
        // This is intentionally left empty
    }

    /**
     * Writes a service that isn't an image service.
     *
     * @param aWriter The JSON writer
     * @param aService The service
     * @throws IllegalArgumentException If the service type is not supported
     */
    static void write(final JsonWriter aWriter, final Service aService) {
        if (isCookie(aService)) {
            writeCookie(aWriter, aService);
        } else if (aService instanceof AuthTokenService1 token) {
            writeToken(aWriter, token);
        } else if (aService instanceof PhysicalDimsService dims) {
            writePhysicalDims(aWriter, dims);
        } else if (aService instanceof GeoJsonService geoJson) {
            writeGeoJson(aWriter, geoJson);
        } else if (aService instanceof OtherService2 v2) {
            writeOther(aWriter, v2, true);
        } else if (aService instanceof OtherService3 v3) {
            writeOther(aWriter, v3, false);
        } else {
            throw new IllegalArgumentException("Unsupported service type: " + aService.getClass().getName());
        }
    }

    /**
     * Checks whether a service is one of the auth cookie services.
     *
     * @param aService The service
     * @return {@code true} if the service is a cookie service
     */
    private static boolean isCookie(final Service aService) {
        return aService instanceof LoginCookieService1 || aService instanceof ClickthroughCookieService1
                || aService instanceof ExternalCookieService1 || aService instanceof KioskCookieService1;
    }

    /**
     * Writes an auth cookie service. Login and clickthrough services carry a label and always write their nested
     * services, while external and kiosk services don't.
     *
     * @param aWriter The JSON writer
     * @param aService The cookie service
     */
    private static void writeCookie(final JsonWriter aWriter, final Service aService) {
        aWriter.beginObject();

        if (aService instanceof LoginCookieService1 login) {
            writeCookieHeader(aWriter, login.getContext(), login.getID(), login.getType(), login.getProfile());
            writeText(aWriter, JsonKeys.LABEL, login.getLabel());
            writeUserMediatedText(aWriter, login.getHeader(), login.getDescription(), login.getConfirmLabel());
            writeCookieFailure(aWriter, login.getFailureHeader(), login.getFailureDescription());
            writeAllServices(aWriter, login.getServices());
        } else if (aService instanceof ClickthroughCookieService1 clickthrough) {
            writeCookieHeader(aWriter, clickthrough.getContext(), clickthrough.getID(), clickthrough.getType(),
                    clickthrough.getProfile());
            writeText(aWriter, JsonKeys.LABEL, clickthrough.getLabel());
            writeUserMediatedText(aWriter, clickthrough.getHeader(), clickthrough.getDescription(),
                    clickthrough.getConfirmLabel());
            writeCookieFailure(aWriter, clickthrough.getFailureHeader(), clickthrough.getFailureDescription());
            writeAllServices(aWriter, clickthrough.getServices());
        } else if (aService instanceof ExternalCookieService1 external) {
            writeCookieHeader(aWriter, external.getContext(), external.getID(), external.getType(),
                    external.getProfile());
            writeCookieFailure(aWriter, external.getFailureHeader(), external.getFailureDescription());

            ServiceWriter.writeServices(aWriter, external.getServices());
        } else {
            final KioskCookieService1 kiosk = (KioskCookieService1) aService;

            writeCookieHeader(aWriter, kiosk.getContext(), kiosk.getID(), kiosk.getType(), kiosk.getProfile());
            writeCookieFailure(aWriter, kiosk.getFailureHeader(), kiosk.getFailureDescription());

            ServiceWriter.writeServices(aWriter, kiosk.getServices());
        }

        aWriter.endObject();
    }

    /**
     * Writes the identifying fields shared by the cookie services: the context, the ID, the type and the profile.
     *
     * @param aWriter The JSON writer
     * @param aContext The context
     * @param aID The optional ID
     * @param aType The optional type
     * @param aProfile The optional profile
     */
    private static void writeCookieHeader(final JsonWriter aWriter, final String aContext, final Optional<String> aID,
            final Optional<String> aType, final Optional<Service.Profile> aProfile) {
        writeText(aWriter, JsonKeys.CONTEXT, aContext);
        writeOptional(aWriter, JsonKeys.V2_ID, aID);
        writeOptional(aWriter, JsonKeys.V2_TYPE, aType);
        writeProfile(aWriter, aProfile);
    }

    /**
     * Writes the header, description and confirmation label of a user-mediated cookie service, if present.
     *
     * @param aWriter The JSON writer
     * @param aHeader The header, or {@code null}
     * @param aDescription The description, or {@code null}
     * @param aConfirmLabel The confirmation label, or {@code null}
     */
    private static void writeUserMediatedText(final JsonWriter aWriter, final String aHeader,
            final String aDescription, final String aConfirmLabel) {
        writeText(aWriter, JsonKeys.HEADER, aHeader);
        writeText(aWriter, JsonKeys.DESCRIPTION, aDescription);
        writeText(aWriter, JsonKeys.CONFIRM_LABEL, aConfirmLabel);
    }

    /**
     * Writes the failure header and description of a cookie service, if present.
     *
     * @param aWriter The JSON writer
     * @param aFailureHeader The optional failure header
     * @param aFailureDescription The optional failure description
     */
    private static void writeCookieFailure(final JsonWriter aWriter, final Optional<String> aFailureHeader,
            final Optional<String> aFailureDescription) {
        writeOptional(aWriter, JsonKeys.FAILURE_HEADER, aFailureHeader);
        writeOptional(aWriter, JsonKeys.FAILURE_DESCRIPTION, aFailureDescription);
    }

    /**
     * Writes an auth token service, which has an ID, a type and a profile.
     *
     * @param aWriter The JSON writer
     * @param aService The token service
     */
    private static void writeToken(final JsonWriter aWriter, final AuthTokenService1 aService) {
        aWriter.beginObject();
        writeOptional(aWriter, JsonKeys.V2_ID, aService.getID());
        writeOptional(aWriter, JsonKeys.V2_TYPE, aService.getType());
        writeProfile(aWriter, aService.getProfile());
        aWriter.endObject();
    }

    /**
     * Writes a physical dimensions service, with its scale and units.
     *
     * @param aWriter The JSON writer
     * @param aService The physical dimensions service
     */
    private static void writePhysicalDims(final JsonWriter aWriter, final PhysicalDimsService aService) {
        aWriter.beginObject();
        writeOptional(aWriter, JsonKeys.ID, aService.getID());
        writeProfile(aWriter, aService.getProfile());
        aWriter.name(JsonKeys.PHYSICAL_SCALE);
        aWriter.value(aService.getPhysicalScale());
        writeText(aWriter, JsonKeys.PHYSICAL_UNITS, aService.getPhysicalUnits());
        ServiceWriter.writeServices(aWriter, aService.getServices());
        aWriter.endObject();
    }

    /**
     * Writes a GeoJSON service, which has a context, an ID and an optional type.
     *
     * @param aWriter The JSON writer
     * @param aService The GeoJSON service
     */
    private static void writeGeoJson(final JsonWriter aWriter, final GeoJsonService aService) {
        aWriter.beginObject();
        writeText(aWriter, JsonKeys.CONTEXT, aService.getContext());
        writeOptional(aWriter, JsonKeys.ID, aService.getID());
        writeOptional(aWriter, JsonKeys.TYPE, aService.getType());
        ServiceWriter.writeServices(aWriter, aService.getServices());
        aWriter.endObject();
    }

    /**
     * Writes an other service, which uses the version 2 or the version 3 keys.
     *
     * @param aWriter The JSON writer
     * @param aService The other service
     * @param aVersion2 Whether the service uses the version 2 keys
     */
    private static void writeOther(final JsonWriter aWriter, final Service aService, final boolean aVersion2) {
        aWriter.beginObject();
        writeOptional(aWriter, aVersion2 ? JsonKeys.V2_ID : JsonKeys.ID, aService.getID());
        writeOptional(aWriter, aVersion2 ? JsonKeys.V2_TYPE : JsonKeys.TYPE, aService.getType());
        writeProfile(aWriter, aService.getProfile());
        ServiceWriter.writeServices(aWriter, aService.getServices());

        writeFormat(aWriter, aService);

        aWriter.endObject();
    }

    /**
     * Writes the nested services of a cookie service. The array is always written, even when empty, as Jackson does.
     *
     * @param aWriter The JSON writer
     * @param aServices The nested services
     */
    private static void writeAllServices(final JsonWriter aWriter, final List<Service> aServices) {
        aWriter.name(JsonKeys.SERVICE);
        aWriter.beginArray();
        aServices.forEach(service -> ServiceWriter.write(aWriter, service));
        aWriter.endArray();
    }

    /**
     * Writes the format of an other service, if it has one.
     *
     * @param aWriter The JSON writer
     * @param aService The other service
     */
    private static void writeFormat(final JsonWriter aWriter, final Service aService) {
        if (aService instanceof OtherService2 v2) {
            v2.getFormat().ifPresent(format -> writeText(aWriter, JsonKeys.FORMAT, format.toString()));
        } else if (aService instanceof OtherService3 v3) {
            v3.getFormat().ifPresent(format -> writeText(aWriter, JsonKeys.FORMAT, format.toString()));
        }
    }

    /**
     * Writes the profile label, if the service has a profile.
     *
     * @param aWriter The JSON writer
     * @param aProfile The optional profile
     */
    private static void writeProfile(final JsonWriter aWriter, final Optional<Service.Profile> aProfile) {
        aProfile.ifPresent(profile -> writeText(aWriter, JsonKeys.PROFILE, profile.label()));
    }

    /**
     * Writes an optional string field, if it is present.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The optional value
     */
    private static void writeOptional(final JsonWriter aWriter, final String aName, final Optional<String> aValue) {
        aValue.ifPresent(value -> writeText(aWriter, aName, value));
    }

    /**
     * Writes a string field, if the value is not {@code null}.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The value, or {@code null}
     */
    private static void writeText(final JsonWriter aWriter, final String aName, final String aValue) {
        if (aValue != null) {
            aWriter.name(aName);
            aWriter.value(aValue);
        }
    }
}
