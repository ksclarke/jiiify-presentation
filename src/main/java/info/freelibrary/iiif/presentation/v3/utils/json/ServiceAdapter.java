package info.freelibrary.iiif.presentation.v3.utils.json;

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
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * A JSONB adapter for services.
 */
public final class ServiceAdapter implements JsonAdapter<Service> {

    @Override
    public Service fromJson(final JsonReader aReader) {
        return fromTree(JsonTrees.read(aReader));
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
    static Service fromTree(final JsonTree aNode) {
        if (isImageService(aNode)) {
            return readImageService(aNode);
        }

        return OtherServiceReader.read(aNode);
    }

    /**
     * Gets the first profile label from a service tree, which may be a single value or an array.
     *
     * @param aNode A service tree
     * @return The profile label, or {@code null} if the service has no profile
     */
    private static String profileLabel(final JsonTree aNode) {
        final JsonTree profile = aNode.get(JsonKeys.PROFILE);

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
    private static boolean isImageService(final JsonTree aNode) {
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
    private static Service readImageService(final JsonTree aNode) {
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
    private static String requireID(final JsonTree aNode, final String aKey) {
        JsonTree id = aNode.get(aKey);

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
    private static void applyImageFields(final JsonTree aNode, final ImageService aService) {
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
    static void applyServices(final JsonTree aNode, final Service aService) {
        final JsonTree services = aNode.get(JsonKeys.SERVICE);

        if (services != null) {
            final List<Service> nested = new ArrayList<>();

            for (final JsonTree item : elements(services)) {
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
    private static List<JsonTree> elements(final JsonTree aNode) {
        final List<JsonTree> items = new ArrayList<>();

        if (aNode.isArray()) {
            aNode.forEach(items::add);
        } else {
            items.add(aNode);
        }

        return items;
    }

    /**
     * Gets the items of a field that the Image API requires to be an array. A value that isn't an array is ignored.
     *
     * @param aNode A JSON node, or {@code null}
     * @return The array's items, or none if the node isn't an array
     */
    private static List<JsonTree> arrayItems(final JsonTree aNode) {
        final List<JsonTree> items = new ArrayList<>();

        if (aNode != null && aNode.isArray()) {
            aNode.forEach(items::add);
        }

        return items;
    }

    /**
     * Reads a list of labelled values, skipping any value that the label lookup doesn't recognize.
     *
     * @param <T> The type of labelled value
     * @param aNode A JSON array of labels, or {@code null}; a value that isn't an array is ignored
     * @param aLookup Finds a value from its label
     * @return The recognized values
     */
    private static <T> List<T> readLabels(final JsonTree aNode, final Function<String, Optional<T>> aLookup) {
        final List<T> values = new ArrayList<>();

        for (final JsonTree item : arrayItems(aNode)) {
            aLookup.apply(item.asText()).ifPresent(values::add);
        }

        return values;
    }

    /**
     * Reads the tiles of an image service.
     *
     * @param aNode A JSON array of tiles, or {@code null}; a value that isn't an array is ignored
     * @return The tiles
     */
    private static List<Tile> readTiles(final JsonTree aNode) {
        final List<Tile> tiles = new ArrayList<>();

        for (final JsonTree item : arrayItems(aNode)) {
            tiles.add(readTile(item));
        }

        return tiles;
    }

    /**
     * Reads a single tile.
     *
     * @param aNode A tile object
     * @return The tile
     */
    static Tile readTile(final JsonTree aNode) {
        return new Tile(aNode.path(JsonKeys.WIDTH).asInt(), aNode.path(JsonKeys.HEIGHT).asInt(),
                scaleFactors(aNode.get(ImageAPI.SCALE_FACTORS)));
    }

    /**
     * Reads the scale factors of a tile.
     *
     * @param aNode A JSON array of scale factors, or {@code null}
     * @return The scale factors
     */
    private static int[] scaleFactors(final JsonTree aNode) {
        final List<JsonTree> items = aNode == null ? List.of() : elements(aNode);
        final int[] factors = new int[items.size()];

        for (int index = 0; index < factors.length; index++) {
            factors[index] = items.get(index).asInt();
        }

        return factors;
    }

    /**
     * Reads the sizes of an image service.
     *
     * @param aNode A JSON array of sizes, or {@code null}; a value that isn't an array is ignored
     * @return The sizes
     */
    private static List<Size> readSizes(final JsonTree aNode) {
        final List<Size> sizes = new ArrayList<>();

        for (final JsonTree item : arrayItems(aNode)) {
            sizes.add(readSize(item));
        }

        return sizes;
    }

    /**
     * Reads a single size.
     *
     * @param aNode A size object
     * @return The size
     */
    static Size readSize(final JsonTree aNode) {
        return new Size(aNode.path(JsonKeys.WIDTH).asInt(), aNode.path(JsonKeys.HEIGHT).asInt());
    }
}
