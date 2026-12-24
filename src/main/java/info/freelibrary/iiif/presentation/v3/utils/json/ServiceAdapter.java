package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.ImageService;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import java.util.ArrayList;
import java.util.List;

/**
 * A JSONB adapter for services.
 */
final class ServiceAdapter implements JsonAdapter<Service> {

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
            return ImageServiceReader.read(aNode);
        }

        return OtherServiceReader.read(aNode);
    }

    /**
     * Gets the first profile label from a service tree, which may be a single value or an array.
     *
     * @param aNode A service tree
     * @return The profile label, or {@code null} if the service has no profile
     */
    static String profileLabel(final JsonTree aNode) {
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
    static List<JsonTree> elements(final JsonTree aNode) {
        final List<JsonTree> items = new ArrayList<>();

        if (aNode.isArray()) {
            aNode.forEach(items::add);
        } else {
            items.add(aNode);
        }

        return items;
    }

}
