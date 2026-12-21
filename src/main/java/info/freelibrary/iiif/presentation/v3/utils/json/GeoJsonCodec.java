package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.exts.geo.BoundingBox;
import info.freelibrary.iiif.presentation.v3.exts.geo.Geometry;
import info.freelibrary.iiif.presentation.v3.exts.geo.LineString;
import info.freelibrary.iiif.presentation.v3.exts.geo.MultiLineString;
import info.freelibrary.iiif.presentation.v3.exts.geo.MultiPoint;
import info.freelibrary.iiif.presentation.v3.exts.geo.Point;
import info.freelibrary.iiif.presentation.v3.exts.geo.Properties;
import info.freelibrary.iiif.presentation.v3.properties.Property;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Reads and writes the GeoJSON parts of a navigation place: geometries, feature properties and bounding boxes. Each
 * geometry is read from a tree, so its coordinates are checked before they are used.
 */
final class GeoJsonCodec {

    /** The number of values in a two-dimensional bounding box. */
    private static final int BOX_2D = 4;

    /** The number of values in a three-dimensional bounding box. */
    private static final int BOX_3D = 6;

    /** The number of values in a point's coordinates. */
    private static final int POINT_SIZE = 2;

    /** The message for a geometry type that the model does not support. */
    private static final String UNSUPPORTED_GEOMETRY = "Unsupported geometry type: ";

    /**
     * Prevents instantiation of this codec.
     */
    private GeoJsonCodec() {
        // This intentionally left empty
    }

    /**
     * Reads a geometry from its tree.
     *
     * @param aNode A GeoJSON geometry object
     * @return The geometry
     * @throws IllegalArgumentException If the geometry type is missing, unknown or unsupported, or its coordinates are
     *         malformed
     */
    static Geometry readGeometry(final JsonTree aNode) {
        final Geometry.Type type = geometryType(aNode);
        final JsonTree coordinates = aNode.get(JsonKeys.COORDINATES);

        if (coordinates == null || !coordinates.isArray()) {
            throw new IllegalArgumentException("A " + type.label() + " geometry requires coordinates");
        }

        return switch (type) {
            case POINT -> readPoint(coordinates);
            case MULTIPOINT -> new MultiPoint(readPoints(coordinates));
            case LINESTRING -> new LineString(readPoints(coordinates));
            case MULTILINESTRING -> new MultiLineString(readLineStrings(coordinates));
            default -> throw new IllegalArgumentException(UNSUPPORTED_GEOMETRY + type.label());
        };
    }

    /**
     * Gets the type of a geometry.
     *
     * @param aNode A GeoJSON geometry object
     * @return The geometry's type
     * @throws IllegalArgumentException If the geometry type is missing or unknown
     */
    private static Geometry.Type geometryType(final JsonTree aNode) {
        if (!aNode.has(JsonKeys.TYPE)) {
            throw new IllegalArgumentException("A geometry requires a type: " + aNode);
        }

        return Geometry.Type.fromLabel(aNode.path(JsonKeys.TYPE).asText())
                .orElseThrow(() -> new IllegalArgumentException(UNSUPPORTED_GEOMETRY + aNode));
    }

    /**
     * Writes a geometry as a GeoJSON object.
     *
     * @param aWriter The JSON writer
     * @param aGeometry The geometry
     * @throws IllegalArgumentException If the geometry type is not supported
     */
    static void writeGeometry(final JsonWriter aWriter, final Geometry aGeometry) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aGeometry.getType().label());
        aWriter.name(JsonKeys.COORDINATES);

        switch (aGeometry.getType()) {
            case POINT -> writePosition(aWriter, (Point) aGeometry);
            case MULTIPOINT -> writePositions(aWriter, ((MultiPoint) aGeometry).iterator());
            case LINESTRING -> writePositions(aWriter, ((LineString) aGeometry).iterator());
            case MULTILINESTRING -> writeLineStrings(aWriter, ((MultiLineString) aGeometry).iterator());
            default -> throw new IllegalArgumentException(UNSUPPORTED_GEOMETRY + aGeometry.getType());
        }

        aWriter.endObject();
    }

    /**
     * Reads feature properties, which map each property name to a set of internationalized values.
     *
     * @param aNode A JSON object of property names to language maps
     * @return The properties
     */
    static Properties readProperties(final JsonTree aNode) {
        final Properties properties = new Properties();
        final Iterator<Map.Entry<String, JsonTree>> fields = aNode.fields();

        while (fields.hasNext()) {
            final Map.Entry<String, JsonTree> field = fields.next();

            properties.add(new Property(field.getKey(), I18nCodec.fromTree(field.getValue())));
        }

        return properties;
    }

    /**
     * Writes feature properties as an object of property names to language maps.
     *
     * @param aWriter The JSON writer
     * @param aProperties The properties
     */
    static void writeProperties(final JsonWriter aWriter, final Properties aProperties) {
        aWriter.beginObject();

        for (final Property property : aProperties) {
            aWriter.name(property.getName());
            I18nCodec.writeObject(aWriter, property.getI18ns());
        }

        aWriter.endObject();
    }

    /**
     * Reads a bounding box, which GeoJSON writes as an array of four or six numbers.
     *
     * @param aNode A bounding box array
     * @return The bounding box
     * @throws IllegalArgumentException If the array does not hold four or six numbers
     */
    static BoundingBox readBoundingBox(final JsonTree aNode) {
        final int size = aNode.size();

        if (!aNode.isArray() || size != BOX_2D && size != BOX_3D) {
            throw new IllegalArgumentException("A bounding box requires four or six numbers");
        }

        final double west = aNode.get(0).asDouble();
        final double south = aNode.get(1).asDouble();

        if (size == BOX_2D) {
            return new BoundingBox(west, south, aNode.get(2).asDouble(), aNode.get(3).asDouble());
        }

        return new BoundingBox(west, south, aNode.get(2).asDouble(), aNode.get(3).asDouble(),
                aNode.get(4).asDouble(), aNode.get(5).asDouble());
    }

    /**
     * Writes a bounding box as an array of four numbers, or six when it has altitudes.
     *
     * @param aWriter The JSON writer
     * @param aBoundingBox The bounding box
     */
    static void writeBoundingBox(final JsonWriter aWriter, final BoundingBox aBoundingBox) {
        aWriter.beginArray();
        aWriter.value(aBoundingBox.getWest());
        aWriter.value(aBoundingBox.getSouth());

        if (aBoundingBox.getMinAltitude().isPresent()) {
            aWriter.value(aBoundingBox.getMinAltitude().getAsDouble());
        }

        aWriter.value(aBoundingBox.getEast());
        aWriter.value(aBoundingBox.getNorth());

        if (aBoundingBox.getMaxAltitude().isPresent()) {
            aWriter.value(aBoundingBox.getMaxAltitude().getAsDouble());
        }

        aWriter.endArray();
    }

    /**
     * Reads a point from its coordinates.
     *
     * @param aCoordinates A coordinate pair
     * @return The point
     * @throws IllegalArgumentException If the coordinates have fewer than two values
     */
    private static Point readPoint(final JsonTree aCoordinates) {
        if (aCoordinates.size() < POINT_SIZE) {
            throw new IllegalArgumentException("A point requires two coordinates");
        }

        return new Point(aCoordinates.get(0).asDouble(), aCoordinates.get(1).asDouble());
    }

    /**
     * Reads a list of points from an array of coordinate pairs.
     *
     * @param aCoordinates An array of coordinate pairs
     * @return The points
     */
    private static List<Point> readPoints(final JsonTree aCoordinates) {
        final List<Point> points = new ArrayList<>();

        for (final JsonTree coordinates : aCoordinates) {
            points.add(readPoint(coordinates));
        }

        return points;
    }

    /**
     * Reads a list of line strings from an array of point arrays.
     *
     * @param aCoordinates An array of arrays of coordinate pairs
     * @return The line strings
     */
    private static List<LineString> readLineStrings(final JsonTree aCoordinates) {
        final List<LineString> lineStrings = new ArrayList<>();

        for (final JsonTree coordinates : aCoordinates) {
            lineStrings.add(new LineString(readPoints(coordinates)));
        }

        return lineStrings;
    }

    /**
     * Writes a single point's coordinates.
     *
     * @param aWriter The JSON writer
     * @param aPoint The point
     */
    private static void writePosition(final JsonWriter aWriter, final Point aPoint) {
        aWriter.beginArray();
        aWriter.value(aPoint.getX());
        aWriter.value(aPoint.getY());
        aWriter.endArray();
    }

    /**
     * Writes a list of points as an array of coordinate pairs.
     *
     * @param aWriter The JSON writer
     * @param aPoints The points
     */
    private static void writePositions(final JsonWriter aWriter, final Iterator<Point> aPoints) {
        aWriter.beginArray();

        while (aPoints.hasNext()) {
            writePosition(aWriter, aPoints.next());
        }

        aWriter.endArray();
    }

    /**
     * Writes a list of line strings as an array of arrays of coordinate pairs.
     *
     * @param aWriter The JSON writer
     * @param aLineStrings The line strings
     */
    private static void writeLineStrings(final JsonWriter aWriter, final Iterator<LineString> aLineStrings) {
        aWriter.beginArray();

        while (aLineStrings.hasNext()) {
            writePositions(aWriter, aLineStrings.next().iterator());
        }

        aWriter.endArray();
    }
}
