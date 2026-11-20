package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlace;
import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlaceFeature;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * An avaje adapter for navigation places, which are GeoJSON feature collections, using only the public model API. The
 * geometries, properties and bounding boxes of each feature are handled by {@link GeoJsonCodec}.
 */
public final class NavPlaceAdapter implements JsonAdapter<NavPlace> {

    @Override
    public NavPlace fromJson(final JsonReader aReader) {
        return fromTree(JacksonBridgeAdapter.readTree(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final NavPlace aNavPlace) {
        write(aWriter, aNavPlace);
    }

    /**
     * Builds a navigation place from its tree.
     *
     * @param aNode A navigation place tree
     * @return The navigation place
     * @throws IllegalArgumentException If the navigation place has no ID or is not a feature collection, or a feature
     *         is malformed
     */
    static NavPlace fromTree(final JsonNode aNode) {
        final JsonNode id = aNode.get(JsonKeys.ID);

        if (!ContentResourceFactory.has(id)) {
            throw new IllegalArgumentException("A navPlace requires an ID");
        }

        checkType(aNode, JsonKeys.FEATURE_COLLECTION);

        final NavPlace navPlace = new NavPlace(id.asText());
        final JsonNode features = aNode.get(JsonKeys.FEATURES);

        if (features != null && features.isArray()) {
            final List<NavPlaceFeature> list = new ArrayList<>();

            for (final JsonNode feature : features) {
                list.add(readFeature(feature));
            }

            navPlace.setFeatures(list);
        }

        return navPlace;
    }

    /**
     * Writes a navigation place as a GeoJSON feature collection. Its features are always written, as the Jackson
     * serializer does.
     *
     * @param aWriter The JSON writer
     * @param aNavPlace The navigation place
     */
    static void write(final JsonWriter aWriter, final NavPlace aNavPlace) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aNavPlace.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(JsonKeys.FEATURE_COLLECTION);
        aWriter.name(JsonKeys.FEATURES);
        aWriter.beginArray();

        for (final NavPlaceFeature feature : aNavPlace.getFeatures()) {
            writeFeature(aWriter, feature);
        }

        aWriter.endArray();
        aWriter.endObject();
    }

    /**
     * Reads a feature of a navigation place.
     *
     * @param aNode A feature tree
     * @return The feature
     * @throws IllegalArgumentException If the feature is not a feature, or its geometry or bounding box is malformed
     */
    private static NavPlaceFeature readFeature(final JsonNode aNode) {
        checkType(aNode, JsonKeys.FEATURE);

        final NavPlaceFeature feature = new NavPlaceFeature();
        final JsonNode id = aNode.get(JsonKeys.ID);
        final JsonNode properties = aNode.get(JsonKeys.PROPERTIES);
        final JsonNode geometry = aNode.get(JsonKeys.GEOMETRY);
        final JsonNode boundingBox = aNode.get(JsonKeys.BOUNDING_BOX);

        if (ContentResourceFactory.has(id)) {
            feature.setID(id.asText());
        }

        if (properties != null && properties.isObject()) {
            feature.setProperties(GeoJsonCodec.readProperties(properties));
        }

        if (geometry != null && geometry.isObject()) {
            feature.setGeometry(GeoJsonCodec.readGeometry(geometry));
        }

        if (ContentResourceFactory.has(boundingBox)) {
            feature.setBoundingBox(GeoJsonCodec.readBoundingBox(boundingBox));
        }

        return feature;
    }

    /**
     * Writes a feature of a navigation place. Its ID, geometry and bounding box are omitted when they are absent, as
     * the Jackson serializer omits them.
     *
     * @param aWriter The JSON writer
     * @param aFeature The feature
     */
    private static void writeFeature(final JsonWriter aWriter, final NavPlaceFeature aFeature) {
        aWriter.beginObject();

        aFeature.getID().ifPresent(id -> {
            aWriter.name(JsonKeys.ID);
            aWriter.value(id);
        });

        aWriter.name(JsonKeys.TYPE);
        aWriter.value(JsonKeys.FEATURE);
        aWriter.name(JsonKeys.PROPERTIES);
        GeoJsonCodec.writeProperties(aWriter, aFeature.getProperties());

        if (aFeature.getGeometry() != null) {
            aWriter.name(JsonKeys.GEOMETRY);
            GeoJsonCodec.writeGeometry(aWriter, aFeature.getGeometry());
        }

        aFeature.getBoundingBox().ifPresent(box -> {
            aWriter.name(JsonKeys.BOUNDING_BOX);
            GeoJsonCodec.writeBoundingBox(aWriter, box);
        });

        aWriter.endObject();
    }

    /**
     * Checks that a navigation place or feature has the expected GeoJSON type.
     *
     * @param aNode A navigation place or feature tree
     * @param aExpected The expected type
     * @throws IllegalArgumentException If the type is missing or different
     */
    private static void checkType(final JsonNode aNode, final String aExpected) {
        final JsonNode type = aNode.get(JsonKeys.TYPE);

        if (type == null || !aExpected.equals(type.asText())) {
            throw new IllegalArgumentException("Expected a GeoJSON " + aExpected + " but found: "
                    + (type == null ? "no type" : type.asText()));
        }
    }
}
