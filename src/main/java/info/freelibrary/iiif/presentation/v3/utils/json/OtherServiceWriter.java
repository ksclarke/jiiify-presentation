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
import io.avaje.json.JsonWriter;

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
     * Writes an auth cookie service. Login and clickthrough services carry a label, while external and kiosk services
     * don't.
     *
     * @param aWriter The JSON writer
     * @param aService The cookie service
     */
    static void writeCookie(final JsonWriter aWriter, final AuthCookieService aService) {
        aWriter.beginObject();

        switch (aService) {
            case final LoginCookieService1 login -> {
                writeCookieHeader(aWriter, login.getContext(), login.getID(), login.getType(), login.getProfile());
                writeText(aWriter, JsonKeys.LABEL, login.getLabel());
                writeUserMediatedText(aWriter, login.getHeader(), login.getDescription(), login.getConfirmLabel());
                writeCookieFailure(aWriter, login.getFailureHeader(), login.getFailureDescription());
                ServiceWriter.writeServices(aWriter, login.getServices());
            }
            case final ClickthroughCookieService1 clickthrough -> {
                writeCookieHeader(aWriter, clickthrough.getContext(), clickthrough.getID(), clickthrough.getType(),
                        clickthrough.getProfile());
                writeText(aWriter, JsonKeys.LABEL, clickthrough.getLabel());
                writeUserMediatedText(aWriter, clickthrough.getHeader(), clickthrough.getDescription(),
                        clickthrough.getConfirmLabel());
                writeCookieFailure(aWriter, clickthrough.getFailureHeader(), clickthrough.getFailureDescription());
                ServiceWriter.writeServices(aWriter, clickthrough.getServices());
            }
            case final ExternalCookieService1 external -> {
                writeCookieHeader(aWriter, external.getContext(), external.getID(), external.getType(),
                        external.getProfile());
                writeCookieFailure(aWriter, external.getFailureHeader(), external.getFailureDescription());

                ServiceWriter.writeServices(aWriter, external.getServices());
            }
            case final KioskCookieService1 kiosk -> {
                writeCookieHeader(aWriter, kiosk.getContext(), kiosk.getID(), kiosk.getType(), kiosk.getProfile());
                writeCookieFailure(aWriter, kiosk.getFailureHeader(), kiosk.getFailureDescription());

                ServiceWriter.writeServices(aWriter, kiosk.getServices());
            }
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
     * @param aHeader The optional header
     * @param aDescription The optional description
     * @param aConfirmLabel The optional confirmation label
     */
    private static void writeUserMediatedText(final JsonWriter aWriter, final Optional<String> aHeader,
            final Optional<String> aDescription, final Optional<String> aConfirmLabel) {
        writeOptional(aWriter, JsonKeys.HEADER, aHeader);
        writeOptional(aWriter, JsonKeys.DESCRIPTION, aDescription);
        writeOptional(aWriter, JsonKeys.CONFIRM_LABEL, aConfirmLabel);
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
    static void writeToken(final JsonWriter aWriter, final AuthTokenService1 aService) {
        aWriter.beginObject();
        writeOptional(aWriter, JsonKeys.V2_ID, aService.getID());
        writeOptional(aWriter, JsonKeys.V2_TYPE, aService.getType());
        writeProfile(aWriter, aService.getProfile());
        aWriter.endObject();
    }

    /**
     * Writes a physical dimensions service, with its context, scale and units.
     *
     * @param aWriter The JSON writer
     * @param aService The physical dimensions service
     */
    static void writePhysicalDims(final JsonWriter aWriter, final PhysicalDimsService aService) {
        aWriter.beginObject();
        writeText(aWriter, JsonKeys.CONTEXT, aService.getContext());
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
    static void writeGeoJson(final JsonWriter aWriter, final GeoJsonService aService) {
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
    static void writeOther(final JsonWriter aWriter, final OtherService aService, final boolean aVersion2) {
        aWriter.beginObject();
        writeOptional(aWriter, aVersion2 ? JsonKeys.V2_ID : JsonKeys.ID, aService.getID());
        writeOptional(aWriter, aVersion2 ? JsonKeys.V2_TYPE : JsonKeys.TYPE, aService.getType());
        writeProfile(aWriter, aService.getProfile());

        switch (aService) {
            case final OtherService2 v2 -> v2.getLabel().ifPresent(label -> writeText(aWriter, JsonKeys.LABEL, label));
            case final OtherService3 v3 -> v3.getLabel().ifPresent(label -> {
                aWriter.name(JsonKeys.LABEL);
                I18nCodec.writeObject(aWriter, label.getI18ns());
            });
        }

        ServiceWriter.writeServices(aWriter, aService.getServices());

        aService.getFormat().ifPresent(format -> writeText(aWriter, JsonKeys.FORMAT, format.toString()));

        aWriter.endObject();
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
