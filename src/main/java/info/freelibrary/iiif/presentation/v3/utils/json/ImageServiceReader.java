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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Reads image services from service trees. Other services are read by {@link OtherServiceReader}.
 */
final class ImageServiceReader {

    /**
     * Prevents instantiation of this utility class.
     */
    private ImageServiceReader() {
        // This is intentionally left empty
    }

    /**
     * Builds an image service from a service tree.
     *
     * @param aNode A service tree
     * @return The image service
     * @throws IllegalArgumentException If the service has no ID
     */
    static Service read(final JsonTree aNode) {
        final String label = ServiceAdapter.profileLabel(aNode);
        final Optional<ImageService3.Profile> v3Profile = ImageService3.Profile.fromLabel(label);
        final ImageService service;

        if (v3Profile.isPresent()) {
            service = new ImageService3(requireID(aNode, JsonKeys.ID), v3Profile.get());
        } else {
            service = new ImageService2(requireID(aNode, JsonKeys.V2_ID), ImageService2.Profile.fromLabel(label).get());
        }

        applyImageFields(aNode, service);

        if (service instanceof ImageService2) {
            applyVersion2Profile(aNode, service);
        }

        ServiceAdapter.applyServices(aNode, service);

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
     * Applies the extra formats and qualities of an Image API 2 service, which it lists in an object in its profile
     * array, after the profile's label. Any other fields of that object aren't modeled, so they're not kept.
     *
     * @param aNode A service tree
     * @param aService The image service to populate
     */
    private static void applyVersion2Profile(final JsonTree aNode, final ImageService aService) {
        for (final JsonTree item : arrayItems(aNode.get(JsonKeys.PROFILE))) {
            if (item.isObject()) {
                final List<Format> formats = readLabels(item.get(ImageAPI.FORMATS), Format::fromLabel);
                final List<Quality> qualities = readLabels(item.get(ImageAPI.QUALITIES), Quality::fromLabel);

                if (!formats.isEmpty()) {
                    aService.setExtraFormats(formats);
                }

                if (!qualities.isEmpty()) {
                    aService.setExtraQualities(qualities);
                }
            }
        }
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
        final List<JsonTree> items = aNode == null ? List.of() : ServiceAdapter.elements(aNode);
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
