package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import io.avaje.jsonb.Jsonb;

/**
 * Checks the services other than image services round-trip through avaje with the same tree as Jackson.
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

    /** The physical dimensions service JSON. */
    private static final String DIMS_JSON = "{\"id\":\"https://example.org/dims\","
            + "\"profile\":\"http://iiif.io/api/annex/services/physdim/v1/\",\"physicalScale\":0.0005,"
            + "\"physicalUnits\":\"in\"}";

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
     * Checks a login cookie service, including its nested token service, against Jackson.
     */
    @Test
    public void testLoginCookieParity() throws Exception {
        assertParity(LOGIN_JSON);
    }

    /**
     * Checks a clickthrough cookie service against Jackson.
     */
    @Test
    public void testClickthroughCookieParity() throws Exception {
        assertParity(CLICKTHROUGH_JSON);
    }

    /**
     * Checks an external cookie service against Jackson.
     */
    @Test
    public void testExternalCookieParity() throws Exception {
        assertParity(EXTERNAL_JSON);
    }

    /**
     * Checks a kiosk cookie service against Jackson.
     */
    @Test
    public void testKioskCookieParity() throws Exception {
        assertParity(KIOSK_JSON);
    }

    /**
     * Checks a physical dimensions service against Jackson.
     */
    @Test
    public void testPhysicalDimsParity() throws Exception {
        assertParity(DIMS_JSON);
    }

    /**
     * Checks a GeoJSON service against Jackson.
     */
    @Test
    public void testGeoJsonParity() throws Exception {
        assertParity(GEO_JSON);
    }

    /**
     * Checks a version 2 other service, including its format, against Jackson.
     */
    @Test
    public void testOtherService2Parity() throws Exception {
        assertParity(V2_JSON);
    }

    /**
     * Checks a version 3 other service against Jackson.
     */
    @Test
    public void testOtherService3Parity() throws Exception {
        assertParity(V3_JSON);
    }

    /**
     * Checks a login cookie service without a label is rejected.
     */
    @Test
    public void testLoginWithoutLabelRejected() {
        assertThrows(IllegalArgumentException.class, () -> readAvaje(MISSING_LABEL_JSON));
    }

    /**
     * Reads a service through avaje and compares its written tree with the Jackson round trip.
     *
     * @param aJson The service JSON
     * @throws Exception If the round trip fails
     */
    private static void assertParity(final String aJson) throws Exception {
        final JsonNode expected = JSON.readTree(JSON.writeValueAsString(JSON.readValue(aJson, Service.class)));
        final JsonNode actual = JSON.readTree(writeAvaje(readAvaje(aJson)));

        assertEquals(expected, actual);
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
