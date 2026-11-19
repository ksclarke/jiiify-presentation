package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.ImageService;
import info.freelibrary.iiif.presentation.v3.services.ImageService2;
import info.freelibrary.iiif.presentation.v3.services.ImageService3;
import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.ImageAPI;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * A JSONB adapter for services. Image services are built natively through the public model API; other services are
 * delegated to Jackson for now.
 */
public final class ServiceAdapter implements JsonAdapter<Service> {

    @Override
    public Service fromJson(final JsonReader aReader) {
        return fromTree(JacksonBridgeAdapter.readTree(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Service aService) {
        if (aService == null) {
            aWriter.nullValue();
        } else {
            ServiceWriter.write(aWriter, aService);
        }
    }

    /**
     * Builds a service from a tree. Nested services are built from the tree too, so no avaje reader is nested inside
     * another one.
     *
     * @param aNode A service tree
     * @return The service
     * @throws IllegalArgumentException If an image service has no ID
     */
    static Service fromTree(final JsonNode aNode) {
        if (isImageService(aNode)) {
            return readImageService(aNode);
        }

        return JacksonBridgeAdapter.treeToValue(aNode, Service.class);
    }

    /**
     * Gets the first profile label from a service tree, which may be a single value or an array.
     *
     * @param aNode A service tree
     * @return The profile label, or {@code null} if the service has no profile
     */
    private static String profileLabel(final JsonNode aNode) {
        final JsonNode profile = aNode.get(JsonKeys.PROFILE);

        if (profile == null) {
            return null;
        }

        if (profile.isArray()) {
            return profile.isEmpty() ? null : profile.get(0).asText();
        }

        return profile.asText();
    }

    /**
     * Checks whether a service tree describes an image service, using its first profile.
     *
     * @param aNode A service tree
     * @return {@code true} if the profile is an image service profile
     */
    private static boolean isImageService(final JsonNode aNode) {
        final String label = profileLabel(aNode);

        return label != null && ImageService.Profile.fromLabel(label).isPresent();
    }

    /**
     * Builds an image service from a service tree.
     *
     * @param aNode A service tree
     * @return The image service
     * @throws IllegalArgumentException If the service has no ID
     */
    private static Service readImageService(final JsonNode aNode) {
        final String label = profileLabel(aNode);
        final Optional<ImageService3.Profile> v3Profile = ImageService3.Profile.fromLabel(label);
        final ImageService service;

        if (v3Profile.isPresent()) {
            service = new ImageService3(requireID(aNode, JsonKeys.ID), v3Profile.get());
        } else {
            service = new ImageService2(requireID(aNode, JsonKeys.V2_ID), ImageService2.Profile.fromLabel(label).get());
        }

        applyImageFields(aNode, service);
        applyServices(aNode, service);

        return service;
    }

    /**
     * Gets a required ID from a service tree, falling back to the version 2 key.
     *
     * @param aNode A service tree
     * @param aKey The key that holds the ID
     * @return The ID
     * @throws IllegalArgumentException If the ID is missing
     */
    private static String requireID(final JsonNode aNode, final String aKey) {
        JsonNode id = aNode.get(aKey);

        if (id == null) {
            id = aNode.get(JsonKeys.V2_ID);
        }

        if (id == null || id.asText().isEmpty()) {
            throw new IllegalArgumentException("A service requires an ID: " + aKey);
        }

        return id.asText();
    }

    /**
     * Applies the image-specific fields of a service tree to an image service.
     *
     * @param aNode A service tree
     * @param aService The image service to populate
     */
    private static void applyImageFields(final JsonNode aNode, final ImageService aService) {
        if (aNode.has(ImageAPI.PROTOCOL)) {
            aService.setProtocol(true);
        }

        if (aNode.has(JsonKeys.WIDTH)) {
            aService.setWidth(aNode.get(JsonKeys.WIDTH).asInt());
        }

        if (aNode.has(JsonKeys.HEIGHT)) {
            aService.setHeight(aNode.get(JsonKeys.HEIGHT).asInt());
        }

        final List<Format> formats = readLabels(aNode.get(ImageAPI.EXTRA_FORMATS), Format::fromLabel);

        if (!formats.isEmpty()) {
            aService.setExtraFormats(formats);
        }

        final List<Quality> qualities = readLabels(aNode.get(ImageAPI.EXTRA_QUALITIES), Quality::fromLabel);

        if (!qualities.isEmpty()) {
            aService.setExtraQualities(qualities);
        }

        final List<Tile> tiles = readTiles(aNode.get(ImageAPI.TILES));

        if (!tiles.isEmpty()) {
            aService.setTiles(tiles);
        }

        final List<Size> sizes = readSizes(aNode.get(ImageAPI.SIZES));

        if (!sizes.isEmpty()) {
            aService.setSizes(sizes);
        }
    }

    /**
     * Reads nested services from a service tree, building each one from its tree.
     *
     * @param aNode A service tree
     * @param aService The service to populate
     */
    private static void applyServices(final JsonNode aNode, final Service aService) {
        final JsonNode services = aNode.get(JsonKeys.SERVICE);

        if (services != null) {
            final List<Service> nested = new ArrayList<>();

            for (final JsonNode item : elements(services)) {
                nested.add(fromTree(item));
            }

            aService.setServices(nested);
        }
    }

    /**
     * Gets the items of a field that may hold a single value or an array.
     *
     * @param aNode A JSON node
     * @return The items, which holds the node itself when it isn't an array
     */
    private static List<JsonNode> elements(final JsonNode aNode) {
        final List<JsonNode> items = new ArrayList<>();

        if (aNode.isArray()) {
            aNode.forEach(items::add);
        } else {
            items.add(aNode);
        }

        return items;
    }

    /**
     * Reads a list of labelled values, skipping any value that the label lookup doesn't recognize.
     *
     * @param <T> The type of labelled value
     * @param aNode A JSON array of labels, or {@code null}
     * @param aLookup Finds a value from its label
     * @return The recognized values
     */
    private static <T> List<T> readLabels(final JsonNode aNode, final Function<String, Optional<T>> aLookup) {
        final List<T> values = new ArrayList<>();

        if (aNode != null) {
            for (final JsonNode item : elements(aNode)) {
                aLookup.apply(item.asText()).ifPresent(values::add);
            }
        }

        return values;
    }

    /**
     * Reads the tiles of an image service.
     *
     * @param aNode A JSON array of tiles, or {@code null}
     * @return The tiles
     */
    private static List<Tile> readTiles(final JsonNode aNode) {
        final List<Tile> tiles = new ArrayList<>();

        if (aNode != null) {
            for (final JsonNode item : elements(aNode)) {
                tiles.add(new Tile(item.path(JsonKeys.WIDTH).asInt(), item.path(JsonKeys.HEIGHT).asInt(),
                        scaleFactors(item.get(ImageAPI.SCALE_FACTORS))));
            }
        }

        return tiles;
    }

    /**
     * Reads the scale factors of a tile.
     *
     * @param aNode A JSON array of scale factors, or {@code null}
     * @return The scale factors
     */
    private static int[] scaleFactors(final JsonNode aNode) {
        final List<JsonNode> items = aNode == null ? List.of() : elements(aNode);
        final int[] factors = new int[items.size()];

        for (int index = 0; index < factors.length; index++) {
            factors[index] = items.get(index).asInt();
        }

        return factors;
    }

    /**
     * Reads the sizes of an image service.
     *
     * @param aNode A JSON array of sizes, or {@code null}
     * @return The sizes
     */
    private static List<Size> readSizes(final JsonNode aNode) {
        final List<Size> sizes = new ArrayList<>();

        if (aNode != null) {
            for (final JsonNode item : elements(aNode)) {
                sizes.add(new Size(item.path(JsonKeys.WIDTH).asInt(), item.path(JsonKeys.HEIGHT).asInt()));
            }
        }

        return sizes;
    }
}
