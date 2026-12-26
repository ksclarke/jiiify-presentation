package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.ImageService;
import info.freelibrary.iiif.presentation.v3.services.ImageService2;
import info.freelibrary.iiif.presentation.v3.services.ImageService3;
import info.freelibrary.iiif.presentation.v3.services.image.Feature;
import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.ImageAPI;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Reads image services from service trees. Other services are read by {@link OtherServiceReader}.
 */
final class ImageServiceReader {

    /** The properties every image service supports. */
    private static final Set<String> COMMON = Set.of(JsonKeys.CONTEXT, JsonKeys.PROFILE, ImageAPI.PROTOCOL,
            JsonKeys.WIDTH, JsonKeys.HEIGHT, ImageAPI.SIZES, ImageAPI.TILES, JsonKeys.SERVICE, ImageAPI.EXTRA_FORMATS,
            ImageAPI.EXTRA_QUALITIES);

    /** The properties an Image API 2 service supports. */
    private static final Set<String> VERSION_2 = union(COMMON, JsonKeys.V2_ID, JsonKeys.V2_TYPE);

    /** The properties an Image API 3 service supports; the version 2 keys for the ID and type are accepted too. */
    private static final Set<String> VERSION_3 = union(COMMON, JsonKeys.ID, JsonKeys.TYPE, JsonKeys.V2_ID,
            JsonKeys.V2_TYPE,
            ImageAPI.MAX_WIDTH, ImageAPI.MAX_HEIGHT, ImageAPI.MAX_AREA, ImageAPI.EXTRA_FEATURES,
            ImageAPI.PREFERRED_FORMATS);

    /** The properties of the object in an Image API 2 profile array. */
    private static final Set<String> VERSION_2_PROFILE = Set.of(ImageAPI.FORMATS, ImageAPI.QUALITIES,
            ImageAPI.SUPPORTS, ImageAPI.MAX_WIDTH, ImageAPI.MAX_HEIGHT, ImageAPI.MAX_AREA);

    /** The prefix for the names of an Image API 2 profile object's properties, in warnings. */
    private static final String PROFILE_PREFIX = JsonKeys.PROFILE + ".";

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

        if (service instanceof final ImageService3 v3) {
            applyMaxSizes(aNode, v3);
            v3.setExtraFeatures(readLabels(aNode.get(ImageAPI.EXTRA_FEATURES), Feature::fromLabel, v3,
                    ImageAPI.EXTRA_FEATURES));
            v3.setPreferredFormats(readLabels(aNode.get(ImageAPI.PREFERRED_FORMATS), Format::fromLabel, v3,
                    ImageAPI.PREFERRED_FORMATS));
            UnsupportedProperties.check(aNode, ImageService3.class, VERSION_3);
        } else {
            applyVersion2Profile(aNode, service);
            UnsupportedProperties.check(aNode, ImageService2.class, VERSION_2);
        }

        ServiceAdapter.applyServices(aNode, service);

        return service;
    }

    /**
     * Makes a set from another set and some more names.
     *
     * @param aSet A set of names
     * @param aNames More names
     * @return A set of all the names
     */
    private static Set<String> union(final Set<String> aSet, final String... aNames) {
        final Set<String> names = new HashSet<>(aSet);

        names.addAll(List.of(aNames));

        return Set.copyOf(names);
    }

    /**
     * Applies the largest width, height and area an image service returns. Image API 3 has them at the top level of
     * the service, and Image API 2 in the object in its profile array.
     *
     * @param aNode A service tree, or an Image API 2 profile object
     * @param aService The image service to populate
     */
    private static void applyMaxSizes(final JsonTree aNode, final ImageService aService) {
        final JsonTree area = aNode.get(ImageAPI.MAX_AREA);

        if (aNode.has(ImageAPI.MAX_WIDTH)) {
            aService.setMaxWidth(aNode.get(ImageAPI.MAX_WIDTH).asInt());
        }

        if (aNode.has(ImageAPI.MAX_HEIGHT)) {
            aService.setMaxHeight(aNode.get(ImageAPI.MAX_HEIGHT).asInt());
        }

        if (area != null && area.isNumber()) {
            aService.setMaxArea(area.decimalValue().longValue());
        }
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

        final List<Format> formats = readLabels(aNode.get(ImageAPI.EXTRA_FORMATS), Format::fromLabel, aService,
                ImageAPI.EXTRA_FORMATS);

        if (!formats.isEmpty()) {
            aService.setExtraFormats(formats);
        }

        final List<Quality> qualities = readLabels(aNode.get(ImageAPI.EXTRA_QUALITIES), Quality::fromLabel,
                aService, ImageAPI.EXTRA_QUALITIES);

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
     * Applies the object in an Image API 2 service's profile array, after the profile's label: its formats,
     * qualities, supported features and largest sizes. Its other properties, and any other profile URIs in the array,
     * aren't modeled, so they're warned about and dropped.
     *
     * @param aNode A service tree
     * @param aService The image service to populate
     */
    private static void applyVersion2Profile(final JsonTree aNode, final ImageService aService) {
        final List<JsonTree> items = arrayItems(aNode.get(JsonKeys.PROFILE));

        for (int index = 1; index < items.size(); index++) {
            final JsonTree item = items.get(index);

            if (item.isObject()) {
                final List<Format> formats = readLabels(item.get(ImageAPI.FORMATS), Format::fromLabel, aService,
                        PROFILE_PREFIX + ImageAPI.FORMATS);
                final List<Quality> qualities = readLabels(item.get(ImageAPI.QUALITIES), Quality::fromLabel,
                        aService, PROFILE_PREFIX + ImageAPI.QUALITIES);

                if (!formats.isEmpty()) {
                    aService.setExtraFormats(formats);
                }

                if (!qualities.isEmpty()) {
                    aService.setExtraQualities(qualities);
                }

                aService.setExtraFeatures(readLabels(item.get(ImageAPI.SUPPORTS), Feature::fromLabel, aService,
                        PROFILE_PREFIX + ImageAPI.SUPPORTS));
                applyMaxSizes(item, aService);
                UnsupportedProperties.check(item, ImageService2.class, VERSION_2_PROFILE, PROFILE_PREFIX);
            } else {
                UnsupportedProperties.value(ImageService2.class, JsonKeys.PROFILE, item.asText());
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
     * Reads a list of labelled values. A value that the label lookup doesn't recognize is warned about and skipped.
     *
     * @param <T> The type of labelled value
     * @param aNode A JSON array of labels, or {@code null}; a value that isn't an array is ignored
     * @param aLookup Finds a value from its label
     * @param aService The service the values are read for
     * @param aName The name of the property the values are read from, for warnings
     * @return The recognized values
     */
    private static <T> List<T> readLabels(final JsonTree aNode, final Function<String, Optional<T>> aLookup,
            final ImageService aService, final String aName) {
        final List<T> values = new ArrayList<>();

        for (final JsonTree item : arrayItems(aNode)) {
            final Optional<T> value = aLookup.apply(item.asText());

            if (value.isPresent()) {
                values.add(value.get());
            } else {
                UnsupportedProperties.value(aService.getClass(), aName, item.asText());
            }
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
