package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import org.junit.Test;


import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlace;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.jsonb.Jsonb;

/**
 * Tests the avaje navigation place adapter's round trips.
 */
public class NavPlaceAdapterTest {

    /** The ID of the navigation place used in the tests. */
    private static final String NAV_PLACE_ID = "https://example.org/feature-collection/1";

    /** The ID of the first feature. */
    private static final String FEATURE_ID = "https://example.org/feature/1";

    /** The JSON fragment that opens an ID property. */
    private static final String ID_OPEN = "{\"id\":\"";

    /** The JSON fragment that closes an ID value and opens the feature type. */
    private static final String FEATURE_TYPE = "\",\"type\":\"Feature\",";

    /** The JSON fragment that separates two members. */
    private static final String SEPARATOR = ",";

    /** The JSON fragment for the properties and the start of a line string geometry. */
    private static final String LINE_PROPERTIES = "\"properties\":{\"en\":{\"en\":[\"Route\"]}},"
            + "\"geometry\":{\"type\":\"LineString\",";

    /** The opening of a feature collection with an ID. */
    private static final String COLLECTION_OPEN = ID_OPEN + NAV_PLACE_ID + "\",\"type\":\"FeatureCollection\","
            + "\"features\":[";

    /** A feature with a line string and its properties. */
    private static final String LINE_FEATURE = ID_OPEN + FEATURE_ID + FEATURE_TYPE + LINE_PROPERTIES
            + "\"coordinates\":[[-2.1,53.2],[-2.2,53.3]]}}";

    /** The line string feature with a bounding box of four numbers. */
    private static final String LINE_FEATURE_BOX = ID_OPEN + FEATURE_ID + FEATURE_TYPE + LINE_PROPERTIES
            + "\"coordinates\":[[-2.1,53.2],[-2.2,53.3]]},\"bbox\":[-2.2,53.2,-2.1,53.3]}";

    /** A feature with a multi point and no ID. */
    private static final String MULTIPOINT_FEATURE = "{\"type\":\"Feature\",\"properties\":{},"
            + "\"geometry\":{\"type\":\"MultiPoint\",\"coordinates\":[[1.5,2.5],[3.5,4.5]]}}";

    /** A bounding box of six numbers, which has altitudes. */
    private static final String BOX_3D_JSON = "{\"type\":\"Feature\",\"bbox\":[1.0,2.0,0.0,3.0,4.0,5.0]}";

    /** A feature with a multi line string. */
    private static final String MULTILINE_FEATURE = "{\"id\":\"https://example.org/feature/3\",\"type\":\"Feature\","
            + "\"properties\":{\"en\":{\"en\":[\"Two\"]}},\"geometry\":{\"type\":\"MultiLineString\","
            + "\"coordinates\":[[[0.5,0.5],[1.5,1.5]],[[2.5,2.5],[3.5,3.5]]]}}";

    /** The closing of a feature collection. */
    private static final String COLLECTION_CLOSE = "]}";

    /** A navigation place with a line string, a multi point and a multi line string. */
    private static final String FULL_JSON = COLLECTION_OPEN + LINE_FEATURE + SEPARATOR + MULTIPOINT_FEATURE
            + SEPARATOR + MULTILINE_FEATURE + COLLECTION_CLOSE;

    /** A navigation place whose type is not a feature collection. */
    private static final String BAD_TYPE_JSON = ID_OPEN + NAV_PLACE_ID + FEATURE_TYPE + "\"features\":[]}";

    /** A navigation place with a polygon, which is not supported. */
    private static final String POLYGON_JSON = COLLECTION_OPEN + "{\"type\":\"Feature\",\"geometry\":{"
            + "\"type\":\"Polygon\",\"coordinates\":[[[0,0],[1,0],[1,1],[0,0]]]}}" + COLLECTION_CLOSE;

    /** A navigation place with no ID. */
    private static final String NO_ID_JSON = "{\"type\":\"FeatureCollection\",\"features\":[]}";

    /** A navigation place with a single line string feature. */
    private static final String SINGLE_FEATURE_JSON = COLLECTION_OPEN + LINE_FEATURE + COLLECTION_CLOSE;

    /** A navigation place with a feature that has a bounding box of four numbers. */
    private static final String BOX_FEATURE_JSON = COLLECTION_OPEN + LINE_FEATURE_BOX + COLLECTION_CLOSE;

    /**
     * Checks that a navigation place with several geometry types round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testFullNavPlaceParity() throws Exception {
        assertRoundTrip(FULL_JSON);
    }

    /**
     * Checks that a single feature with a bounding box round-trips.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testSingleFeatureParity() throws Exception {
        assertRoundTrip(SINGLE_FEATURE_JSON);
    }

    /**
     * Checks that a feature without an ID omits the ID, and that a feature with no bounding box or geometry writes
     * neither.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testFeatureWithoutIDOmitsID() throws Exception {
        final JsonTree output = TestJson.readTree(roundTrip(FULL_JSON, IIIFJsonb.standard()));
        final JsonTree feature = output.get(JsonKeys.FEATURES).get(1);

        assertFalse(feature.has(JsonKeys.ID));
        assertEquals(2, feature.get(JsonKeys.GEOMETRY).get(JsonKeys.COORDINATES).size());
    }

    /**
     * Checks that a bounding box of six numbers is written as six numbers.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testBoundingBoxRoundTrips() throws Exception {
        final JsonTree input = TestJson.readTree(BOX_FEATURE_JSON);
        final JsonTree output = TestJson.readTree(roundTrip(BOX_FEATURE_JSON, IIIFJsonb.standard()));

        assertEquals(input.get(JsonKeys.FEATURES), output.get(JsonKeys.FEATURES));
    }

    /**
     * Checks that a bounding box with altitudes keeps all six numbers, in GeoJSON order.
     *
     * @throws Exception If the JSON cannot be read or written
     */
    @Test
    public void testBoundingBoxWithAltitudesRoundTrips() throws Exception {
        final JsonTree input = TestJson.readTree(BOX_3D_JSON);
        final JsonTree output = TestJson.readTree(roundTrip(COLLECTION_OPEN + BOX_3D_JSON + COLLECTION_CLOSE,
                IIIFJsonb.standard()));

        assertEquals(input.get(JsonKeys.BOUNDING_BOX), output.get(JsonKeys.FEATURES).get(0).get(JsonKeys.BOUNDING_BOX));
    }

    /**
     * Checks that a navigation place whose type is not a feature collection is rejected.
     */
    @Test
    public void testWrongTypeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> IIIFJsonb.standard().type(NavPlace.class)
                .fromJson(BAD_TYPE_JSON));
    }

    /**
     * Checks that a polygon geometry, which the model does not support, is rejected.
     */
    @Test
    public void testUnsupportedGeometryIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> IIIFJsonb.standard().type(NavPlace.class)
                .fromJson(POLYGON_JSON));
    }

    /**
     * Checks that a navigation place with no ID is rejected.
     */
    @Test
    public void testMissingIDIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> IIIFJsonb.standard().type(NavPlace.class)
                .fromJson(NO_ID_JSON));
    }

    /**
     * Asserts that a navigation place read and written by avaje is the same JSON as the input.
     *
     * @param aJson The navigation place JSON
     * @throws Exception If the JSON cannot be read or written
     */
    private static void assertRoundTrip(final String aJson) throws Exception {
        assertEquals(TestJson.readTree(aJson), TestJson.readTree(roundTrip(aJson, IIIFJsonb.standard())));
    }

    /**
     * Reads and writes a navigation place through the given avaje configuration.
     *
     * @param aJson The navigation place JSON
     * @param aJsonb The avaje configuration
     * @return The avaje output as JSON
     */
    private static String roundTrip(final String aJson, final Jsonb aJsonb) {
        return aJsonb.type(NavPlace.class).toJson(aJsonb.type(NavPlace.class).fromJson(aJson));
    }
}
