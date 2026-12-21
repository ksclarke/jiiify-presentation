
package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.exts.geo.Geometry;
import info.freelibrary.iiif.presentation.v3.exts.geo.LineString;
import info.freelibrary.iiif.presentation.v3.exts.geo.MultiLineString;
import info.freelibrary.iiif.presentation.v3.exts.geo.MultiPoint;
import info.freelibrary.iiif.presentation.v3.exts.geo.Point;

/**
 * Tests reading navPlace geometries with avaje.
 */
public class GeometryFromJsonTest {

    /**
     * Tests deserializing a valid {@link LineString}.
     */
    @Test
    public void testDeserializeLineString() {
        final LineString lineString = IIIFJsonb.standard().type(LineString.class).fromJson("""
            {
                "type": "LineString",
                "coordinates": [
                    [101.0, 0.0],
                    [102.0, 1.0]
                ]
            }
            """);

        assertEquals(Geometry.Type.LINESTRING, lineString.getType());
    }

    /**
     * Tests deserializing a {@link LineString} that lacks a coordinates array.
     */
    @Test
    public void testDeserializeLineStringWithNonArrayCoordinates() {
        check(requiresCoordinates(Geometry.Type.LINESTRING), LineString.class, """
            { "type": "LineString", "coordinates": "invalid" }
            """);
    }

    /**
     * Tests deserializing a {@link LineString} that lacks coordinates.
     */
    @Test
    public void testDeserializeLineStringWithoutCoordinates() {
        check(requiresCoordinates(Geometry.Type.LINESTRING), LineString.class, """
            { "type": "LineString" }
            """);
    }

    /**
     * Tests deserializing a valid {@link MultiLineString}.
     */
    @Test
    public void testDeserializeMultiLineString() {
        final MultiLineString multiLineString = IIIFJsonb.standard().type(MultiLineString.class).fromJson("""
            {
                "type": "MultiLineString",
                "coordinates": [
                    [
                        [100.0, 0.0],
                        [101.0, 1.0]
                    ],
                    [
                        [102.0, 2.0],
                        [103.0, 3.0]
                    ]
                ]
            }
            """);

        assertEquals(Geometry.Type.MULTILINESTRING, multiLineString.getType());
    }

    /**
     * Tests deserializing a {@link MultiLineString} that lacks a coordinates array.
     */
    @Test
    public void testDeserializeMultiLineStringWithNonArrayCoordinates() {
        check(requiresCoordinates(Geometry.Type.MULTILINESTRING), MultiLineString.class, """
            { "type": "MultiLineString", "coordinates": "invalid" }
            """);
    }

    /**
     * Tests deserializing a {@link MultiLineString} that lacks coordinates.
     */
    @Test
    public void testDeserializeMultiLineStringWithoutCoordinates() {
        check(requiresCoordinates(Geometry.Type.MULTILINESTRING), MultiLineString.class, """
            { "type": "MultiLineString" }
            """);
    }

    /**
     * Tests deserializing a valid {@link MultiPoint}.
     */
    @Test
    public void testDeserializeMultiPoint() {
        final MultiPoint multipoint = IIIFJsonb.standard().type(MultiPoint.class).fromJson("""
            {
                "type": "MultiPoint",
                "coordinates": [
                    [100.0, 0.0],
                    [101.0, 1.0]
                ]
            }
            """);

        assertEquals(Geometry.Type.MULTIPOINT, multipoint.getType());
    }

    /**
     * Tests deserializing a {@link MultiPoint} that lacks a coordinates array.
     */
    @Test
    public void testDeserializeMultiPointWithNonArrayCoordinates() {
        check(requiresCoordinates(Geometry.Type.MULTIPOINT), MultiPoint.class, """
            { "type": "MultiPoint", "coordinates": "invalid" }
            """);
    }

    /**
     * Tests deserializing a {@link MultiPoint} that lacks coordinates.
     */
    @Test
    public void testDeserializeMultiPointWithoutCoordinates() {
        check(requiresCoordinates(Geometry.Type.MULTIPOINT), MultiPoint.class, """
            { "type": "MultiPoint" }
            """);
    }

    /**
     * Tests deserializing a valid {@link Point}.
     */
    @Test
    public void testDeserializePoint() {
        final Point point = IIIFJsonb.standard().type(Point.class).fromJson("""
            { "type": "Point", "coordinates": [ 9.938, 51.533 ] }
            """);

        assertEquals(Geometry.Type.POINT, point.getType());
    }

    /**
     * Tests deserializing a {@link Point} that lacks a coordinates array.
     */
    @Test
    public void testDeserializePointWithNonArrayCoordinates() {
        check(requiresCoordinates(Geometry.Type.POINT), Point.class, """
            { "type": "Point", "coordinates": "invalid" }
            """);
    }

    /**
     * Tests deserializing a {@link Point} that lacks coordinates.
     */
    @Test
    public void testDeserializePointWithoutCoordinates() {
        check(requiresCoordinates(Geometry.Type.POINT), Point.class, """
            { "type": "Point" }
            """);
    }

    /**
     * Tests deserializing a geometry without a type.
     */
    @Test
    public void testMissingType() {
        check("A geometry requires a type: {}", Point.class, "{}");
    }

    /**
     * Tries to serialize a supplied JSON string and checks the expected exception type and message.
     *
     * @param <T> A class type (i.e., the thing being deserialized)
     * @param aSerialization A JSON serialization
     * @param aClass A class to deserialize the JSON into
     * @param aMessage The exception message that's expected
     */
    private <T> void check(final String aMessage, final Class<T> aClass, final String aSerialization) {
        assertEquals(aMessage, assertThrows(IllegalArgumentException.class,
                () -> IIIFJsonb.standard().type(aClass).fromJson(aSerialization)).getMessage());
    }

    /**
     * Gets the message for a geometry of the supplied type that lacks a coordinates array.
     *
     * @param aType A geometry type
     * @return The exception message
     */
    private static String requiresCoordinates(final Geometry.Type aType) {
        return "A " + aType.label() + " geometry requires coordinates";
    }
}
