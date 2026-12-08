package info.freelibrary.iiif.presentation.v3.jsonb;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.NavDate;
import info.freelibrary.iiif.presentation.v3.properties.ViewingDirection;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.CollectionBehavior;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;
import io.avaje.jsonb.Jsonb;

import java.net.URI;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds a collection from its tree, using only the public model API. Navigation place is still bound by Jackson.
 */
final class CollectionReader {

    /** The JSON key of a collection's services. */
    private static final String SERVICES = "services";

    /** The JSON key of a collection's navigation place. */
    private static final String NAV_PLACE = "navPlace";

    /** The label given to a collection item that has none, removed again after the item is built. */
    private static final String PLACEHOLDER_LABEL = "placeholder";

    /** The adapter's JSON builder, used to find the adapters for the values in a collection. */
    private final Jsonb myJsonb;

    /**
     * Creates a collection reader.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a collection
     */
    CollectionReader(final Jsonb aJsonb) {
        myJsonb = aJsonb;
    }

    /**
     * Builds a collection from its tree.
     *
     * @param aNode The collection tree
     * @return The collection
     * @throws IllegalArgumentException If the collection has no ID or no label
     */
    Collection read(final JsonTree aNode) {
        final Collection collection = new Collection(checkedID(aNode), label(aNode));

        applyContexts(collection, aNode.get(JsonKeys.CONTEXT));
        applyDirection(collection, aNode);
        applyNavigation(collection, aNode);
        applyCanvases(collection, aNode);
        ContentLinks.applyLabelAndLinks(myJsonb, collection, aNode, CollectionBehavior::fromLabel);
        ContentBridged.applyProviders(myJsonb, collection, aNode);
        applyItems(collection, aNode.get(JsonKeys.ITEMS));
        ContentBridged.applyServices(collection, aNode);
        applyServices(collection, aNode.get(SERVICES));
        applyAnnotations(collection, aNode.get(JsonKeys.ANNOTATIONS));

        return collection;
    }

    /**
     * Returns the ID of a collection, which must be present.
     *
     * @param aNode The collection tree
     * @return The collection ID
     * @throws IllegalArgumentException If the collection has no ID
     */
    private static String checkedID(final JsonTree aNode) {
        if (!ContentResourceFactory.has(aNode.get(JsonKeys.ID))) {
            throw new IllegalArgumentException("A collection requires an ID");
        }

        return aNode.get(JsonKeys.ID).asText();
    }

    /**
     * Returns the label of a collection, which must be present.
     *
     * @param aNode The collection tree
     * @return The collection label
     * @throws IllegalArgumentException If the collection has no label
     */
    private Label label(final JsonTree aNode) {
        if (!ContentResourceFactory.has(aNode.get(JsonKeys.LABEL))) {
            throw new IllegalArgumentException("A collection requires a label");
        }

        return JsonTrees.bind(myJsonb, Label.class, aNode.get(JsonKeys.LABEL));
    }

    /**
     * Sets the contexts of a collection, if the input has any. Otherwise the collection keeps its default context.
     *
     * @param aCollection The collection
     * @param aNode The context node, which may be a single URI or an array of URIs
     */
    private static void applyContexts(final Collection aCollection, final JsonTree aNode) {
        final List<URI> contexts = new ArrayList<>();

        for (final JsonTree item : ContentResourceFactory.elements(aNode)) {
            contexts.add(URI.create(item.asText()));
        }

        if (!contexts.isEmpty()) {
            aCollection.setContexts(contexts);
        }
    }

    /**
     * Sets the viewing direction of a collection, if it has one.
     *
     * @param aCollection The collection
     * @param aNode The collection tree
     */
    private static void applyDirection(final Collection aCollection, final JsonTree aNode) {
        if (ContentResourceFactory.has(aNode.get(JsonKeys.VIEWING_DIRECTION))) {
            ViewingDirection.fromLabel(aNode.get(JsonKeys.VIEWING_DIRECTION).asText())
                    .ifPresent(aCollection::setViewingDirection);
        }
    }

    /**
     * Sets the navigation date and place of a collection, if it has them.
     *
     * @param aCollection The collection
     * @param aNode The collection tree
     */
    private static void applyNavigation(final Collection aCollection, final JsonTree aNode) {
        final JsonTree navDate = aNode.get(JsonKeys.NAV_DATE);
        final JsonTree navPlace = aNode.get(NAV_PLACE);

        if (ContentResourceFactory.has(navDate)) {
            aCollection.setNavDate(new NavDate(ZonedDateTime.parse(navDate.asText())));
        }

        if (ContentResourceFactory.has(navPlace)) {
            aCollection.setNavPlace(NavPlaceAdapter.fromTree(navPlace));
        }
    }

    /**
     * Sets the placeholder and accompanying canvases of a collection, if it has them.
     *
     * @param aCollection The collection
     * @param aNode The collection tree
     */
    private void applyCanvases(final Collection aCollection, final JsonTree aNode) {
        if (ContentResourceFactory.has(aNode.get(JsonKeys.PLACEHOLDER_CANVAS))) {
            aCollection.setPlaceholderCanvas(JsonTrees.bind(myJsonb, PlaceholderCanvas.class,
                    aNode.get(JsonKeys.PLACEHOLDER_CANVAS)));
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.ACCOMPANYING_CANVAS))) {
            aCollection.setAccompanyingCanvas(JsonTrees.bind(myJsonb, AccompanyingCanvas.class,
                    aNode.get(JsonKeys.ACCOMPANYING_CANVAS)));
        }
    }

    /**
     * Sets the items of a collection. Each item is a manifest or a collection, identified by its type.
     *
     * @param aCollection The collection
     * @param aNode The items node, which may be {@code null}
     * @throws IllegalArgumentException If an item has an unknown type or no ID
     */
    private void applyItems(final Collection aCollection, final JsonTree aNode) {
        final List<Collection.Item> items = new ArrayList<>();

        for (final JsonTree item : ContentResourceFactory.elements(aNode)) {
            items.add(toItem(item));
        }

        aCollection.setItems(items);
    }

    /**
     * Converts one collection item. The item is built from a brief stand-in resource, because the public item
     * constructors take a full manifest or collection.
     *
     * @param aNode The item tree
     * @return The collection item
     * @throws IllegalArgumentException If the item has an unknown type or no ID
     */
    Collection.Item toItem(final JsonTree aNode) {
        final String type = aNode.path(JsonKeys.TYPE).asText();
        final String id = aNode.path(JsonKeys.ID).asText();
        final Collection.Item item;

        if (ResourceTypes.MANIFEST.equals(type)) {
            item = new Collection.Item(new Manifest(id, new Label(PLACEHOLDER_LABEL)));
        } else if (ResourceTypes.COLLECTION.equals(type)) {
            item = new Collection.Item(new Collection(id, new Label(PLACEHOLDER_LABEL)));
        } else {
            throw new IllegalArgumentException("Unknown collection item type: " + type);
        }

        item.setType(type);
        item.clearLabel();

        if (ContentResourceFactory.has(aNode.get(JsonKeys.LABEL))) {
            item.setLabel(JsonTrees.bind(myJsonb, Label.class, aNode.get(JsonKeys.LABEL)));
        }

        final JsonTree navDate = aNode.get(JsonKeys.NAV_DATE);
        final JsonTree navPlace = aNode.get(NAV_PLACE);

        if (ContentResourceFactory.has(navDate)) {
            item.setNavDate(new NavDate(ZonedDateTime.parse(navDate.asText())));
        }

        if (ContentResourceFactory.has(navPlace)) {
            item.setNavPlace(NavPlaceAdapter.fromTree(navPlace));
        }

        final List<ContentResource<?>> thumbnails = new ArrayList<>();

        ContentResourceFactory.elements(aNode.get(JsonKeys.THUMBNAIL))
                .forEach(thumbnail -> thumbnails.add(ContentResources.fromTypedTree(myJsonb, thumbnail)));

        if (!thumbnails.isEmpty()) {
            item.setThumbnails(thumbnails.toArray(new ContentResource<?>[0]));
        }

        return item;
    }

    /**
     * Sets the manifest-level services of a collection.
     *
     * @param aCollection The collection
     * @param aNode The services node, which may be {@code null}
     */
    private static void applyServices(final Collection aCollection, final JsonTree aNode) {
        final List<Service> services = new ArrayList<>();

        for (final JsonTree item : ContentResourceFactory.elements(aNode)) {
            services.add(ServiceAdapter.fromTree(item));
        }

        if (!services.isEmpty()) {
            aCollection.setServiceDefinitions(services);
        }
    }

    /**
     * Sets the annotation pages of a collection.
     *
     * @param aCollection The collection
     * @param aNode The annotations node, which may be {@code null}
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private void applyAnnotations(final Collection aCollection, final JsonTree aNode) {
        final List<AnnotationPage<WebAnnotation>> pages = new ArrayList<>();

        for (final JsonTree item : ContentResourceFactory.elements(aNode)) {
            pages.add(JsonTrees.bind(myJsonb, AnnotationPage.class, item));
        }

        if (!pages.isEmpty()) {
            aCollection.setAnnotations(pages);
        }
    }
}
