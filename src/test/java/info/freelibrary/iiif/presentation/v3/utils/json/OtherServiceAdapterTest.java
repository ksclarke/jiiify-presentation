package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.PhysicalDimsService;

import io.avaje.jsonb.Jsonb;

/**
 * Checks the services other than image services round-trip through avaje.
 */
public class OtherServiceAdapterTest {

    /** The start of every auth cookie service JSON, with its context. */
    private static final String AUTH_START = "{\"@context\":\"http://iiif.io/api/auth/1/context.json\",";

    /** The login cookie service JSON. */
    private static final String LOGIN_JSON = AUTH_START
            + "\"@id\":\"https://example.org/login\",\"@type\":\"AuthCookieService1\","
            + "\"profile\":\"http://iiif.io/api/auth/1/login\",\"label\":\"Login\",\"header\":\"Please log in\","
            + "\"description\":\"Log in for access\",\"confirmLabel\":\"Login\","
            + "\"failureHeader\":\"Failed\",\"failureDescription\":\"Try again\","
            + "\"service\":[{\"@id\":\"https://example.org/token\",\"@type\":\"AuthTokenService1\","
            + "\"profile\":\"http://iiif.io/api/auth/1/token\"}]}";

    /** The clickthrough cookie service JSON. */
    private static final String CLICKTHROUGH_JSON = AUTH_START
            + "\"@id\":\"https://example.org/click\",\"@type\":\"AuthCookieService1\","
            + "\"profile\":\"http://iiif.io/api/auth/1/clickthrough\",\"label\":\"Enter\"}";

    /** The external cookie service JSON. */
    private static final String EXTERNAL_JSON = AUTH_START
            + "\"profile\":\"http://iiif.io/api/auth/1/external\",\"failureHeader\":\"Failed\"}";

    /** The kiosk cookie service JSON. */
    private static final String KIOSK_JSON = AUTH_START
            + "\"@id\":\"https://example.org/kiosk\",\"@type\":\"AuthCookieService1\","
            + "\"profile\":\"http://iiif.io/api/auth/1/kiosk\",\"failureDescription\":\"Ask staff\"}";

    /** The profile field of a physical dimensions service. */
    private static final String DIMS_PROFILE = "\"profile\":\"http://iiif.io/api/annex/services/physdim\",";

    /** The closing units field of a physical dimensions service. */
    private static final String DIMS_UNITS = "\"physicalUnits\":\"in\"}";

    /** The physical dimensions service JSON. */
    private static final String DIMS_JSON = "{\"id\":\"https://example.org/dims\"," + DIMS_PROFILE
            + "\"physicalScale\":0.0005," + DIMS_UNITS;

    /** The opening of a physical dimensions service with its context. */
    private static final String DIMS_CONTEXT = "{\"@context\":\"" + PhysicalDimsService.CONTEXT + "\",";

    /** The GeoJSON service JSON. */
    private static final String GEO_JSON = "{\"@context\":\"http://geojson.org/geojson-ld/geojson-context.jsonld\","
            + "\"id\":\"https://example.org/geo\",\"type\":\"GeoJSON\"}";

    /** The version 2 other service JSON. */
    private static final String V2_JSON = "{\"@id\":\"https://example.org/other2\",\"@type\":\"OtherService\","
            + "\"profile\":\"https://example.org/profile\",\"format\":\"application/json\"}";

    /** The version 3 other service JSON. */
    private static final String V3_JSON = "{\"id\":\"https://example.org/other3\",\"type\":\"OtherService3\","
            + "\"profile\":\"https://example.org/profile3\"}";

    /** The message that identifies a service with no ID. */
    private static final String MISSING_LABEL_JSON = "{\"@id\":\"https://example.org/x\","
            + "\"profile\":\"http://iiif.io/api/auth/1/login\"}";

    /**
     * Checks a login cookie service, including its nested token service.
     */
    @Test
    public void testLoginCookieParity() throws Exception {
        assertRoundTrip(LOGIN_JSON);
    }

    /**
     * Checks a clickthrough cookie service.
     */
    @Test
    public void testClickthroughCookieParity() throws Exception {
        assertRoundTrip(CLICKTHROUGH_JSON);
    }

    /**
     * Checks an external cookie service.
     */
    @Test
    public void testExternalCookieParity() throws Exception {
        // The service's type is written although the input has none
        assertRoundTrip(EXTERNAL_JSON,
                EXTERNAL_JSON.replace(AUTH_START, AUTH_START + "\"@type\":\"AuthCookieService1\","));
    }

    /**
     * Checks a kiosk cookie service.
     */
    @Test
    public void testKioskCookieParity() throws Exception {
        assertRoundTrip(KIOSK_JSON);
    }

    /**
     * Checks a physical dimensions service.
     */
    @Test
    public void testPhysicalDimsParity() throws Exception {
        assertTrue(readAvaje(DIMS_JSON) instanceof PhysicalDimsService);
        // The service is written with its context
        assertRoundTrip(DIMS_JSON, DIMS_CONTEXT + DIMS_JSON.substring(1));
    }

    /**
     * Checks that a physical dimensions service in the form of the specification's example, with a context and no ID,
     * round-trips unchanged.
     */
    @Test
    public void testPhysicalDimsSpecExample() throws Exception {
        assertRoundTrip(DIMS_CONTEXT + DIMS_PROFILE + "\"physicalScale\":0.0025," + DIMS_UNITS);
    }

    /**
     * Checks a GeoJSON service.
     */
    @Test
    public void testGeoJsonParity() throws Exception {
        assertRoundTrip(GEO_JSON);
    }

    /**
     * Checks a version 2 other service, including its format.
     */
    @Test
    public void testOtherService2Parity() throws Exception {
        assertRoundTrip(V2_JSON);
    }

    /**
     * Checks a version 3 other service.
     */
    @Test
    public void testOtherService3Parity() throws Exception {
        assertRoundTrip(V3_JSON);
    }

    /**
     * Checks a login cookie service without a label is rejected.
     */
    @Test
    public void testLoginWithoutLabelRejected() {
        assertThrows(IllegalArgumentException.class, () -> readAvaje(MISSING_LABEL_JSON));
    }

    /**
     * Asserts that a service read and written by avaje is the same JSON as the input.
     *
     * @param aJson The service JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        assertRoundTrip(aJson, aJson);
    }

    /**
     * Asserts that a service read and written by avaje gives the expected JSON, for input the library normalizes.
     *
     * @param aJson The service JSON
     * @param aExpected The JSON expected back
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson, final String aExpected) throws Exception {
        assertEquals(TestJson.readTree(aExpected), TestJson.readTree(writeAvaje(readAvaje(aJson))));
    }

    /**
     * Reads a service through the avaje configuration.
     *
     * @param aJson The service JSON
     * @return The service
     */
    private static Service readAvaje(final String aJson) {
        return IIIFJsonb.standard().type(Service.class).fromJson(aJson);
    }

    /**
     * Writes a service through the avaje configuration.
     *
     * @param aService The service
     * @return The JSON
     */
    private static String writeAvaje(final Service aService) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Service.class).toJson(aService);
    }
}
