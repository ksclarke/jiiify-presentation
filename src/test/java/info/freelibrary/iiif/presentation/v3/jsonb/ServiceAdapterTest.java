package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;


import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.ImageService3;

/**
 * Tests the avaje service adapter's round trips for image services.
 */
public class ServiceAdapterTest {

    /** The type field of a version 3 image service. */
    private static final String IMAGE_SERVICE_TYPE = "\"type\":\"ImageService3\",";

    /** A level 1 image service with tiles, formats, qualities and a protocol. */
    private static final String LEVEL_ONE_JSON = "{\"id\":\"https://example.org/iiif/image\","
            + IMAGE_SERVICE_TYPE
            + "\"profile\":\"level1\",\"protocol\":\"http://iiif.io/api/image\",\"width\":4000,\"height\":3000,"
            + "\"extraFormats\":[\"webp\"],\"extraQualities\":[\"color\"],"
            + "\"tiles\":[{\"width\":256,\"height\":256,\"scaleFactors\":[1,2,4]}],"
            + "\"sizes\":[{\"width\":400,\"height\":300}]}";

    /** A level 0 image service with a size list and no tiles. */
    private static final String LEVEL_ZERO_JSON = "{\"id\":\"https://example.org/iiif/zero\","
            + IMAGE_SERVICE_TYPE
            + "\"profile\":\"level0\",\"sizes\":[{\"width\":100,\"height\":100}]}";

    /** An image service that uses the version 2 keys. */
    private static final String VERSION_TWO_JSON = "{\"@id\":\"https://example.org/iiif/v2\",\"@type\":"
            + "\"ImageService2\",\"profile\":\"http://iiif.io/api/image/2/level1.json\"}";

    /** A service with a nested service. */
    private static final String NESTED_JSON = "{\"id\":\"https://example.org/iiif/nested\","
            + "\"type\":\"ImageService3\",\"profile\":\"level1\",\"service\":[{"
            + "\"@id\":\"https://example.org/auth\",\"@type\":\"AuthCookieService1\","
            + "\"profile\":\"http://iiif.io/api/auth/1/login\",\"label\":\"Login\"}]}";

    /** An image service without an ID. */
    private static final String NO_ID_JSON = "{\"type\":\"ImageService3\",\"profile\":\"level1\"}";

    /**
     * Checks that a level 1 image service with tiles and formats round-trips unchanged.
     */
    @Test
    public void testLevelOneRoundTrip() throws Exception {
        assertRoundTrip(LEVEL_ONE_JSON);
    }

    /**
     * Checks that a level 0 image service with sizes round-trips unchanged.
     */
    @Test
    public void testLevelZeroRoundTrip() throws Exception {
        assertRoundTrip(LEVEL_ZERO_JSON);
    }

    /**
     * Checks that an image service with version 2 keys is read and written with those keys.
     */
    @Test
    public void testVersionTwoKeys() throws Exception {
        final String output = roundTripAvaje(VERSION_TWO_JSON);

        assertTrue(output, output.contains("\"@id\""));
        assertTrue(output, output.contains("\"@type\""));
        assertFalse(output, output.contains("\"id\""));
        assertRoundTrip(VERSION_TWO_JSON);
    }

    /**
     * Checks that a nested service is kept when the image service round-trips.
     */
    @Test
    public void testNestedServiceIsKept() throws Exception {
        final JsonTree nested = TestJson.readTree(roundTripAvaje(NESTED_JSON)).get("service");

        assertNotNull(nested);
        assertEquals(1, nested.size());
        // The nested service gains its auth context and, questionably as in the old Jackson output, an empty service
        // array
        assertRoundTrip(NESTED_JSON, NESTED_JSON
                .replace("[{\"@id\"", "[{\"@context\":\"http://iiif.io/api/auth/1/context.json\",\"@id\"")
                .replace("}]}", ",\"service\":[]}]}"));
    }

    /**
     * Checks that an image service without an ID is rejected.
     */
    @Test
    public void testMissingIDIsRejected() {
        try {
            roundTripAvaje(NO_ID_JSON);
            fail("An image service without an ID should be rejected");
        } catch (final IllegalArgumentException details) {
            assertTrue(details.getMessage(), details.getMessage().contains("requires an ID"));
        }
    }

    /**
     * Checks that a native image service has the expected profile after a round trip.
     */
    @Test
    public void testProfileIsRead() throws Exception {
        final Service service = IIIFJsonb.standard().type(Service.class).fromJson(LEVEL_ONE_JSON);

        assertTrue(service instanceof ImageService3);
        assertEquals(ImageService3.Profile.LEVEL_ONE, service.getProfile().orElseThrow());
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
        assertEquals(TestJson.readTree(aExpected), TestJson.readTree(roundTripAvaje(aJson)));
    }

    /**
     * Reads and writes a service through the avaje configuration.
     *
     * @param aJson The service JSON
     * @return The avaje output as JSON
     */
    private static String roundTripAvaje(final String aJson) {
        final io.avaje.jsonb.Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Service.class).toJson(jsonb.type(Service.class).fromJson(aJson));
    }
}
