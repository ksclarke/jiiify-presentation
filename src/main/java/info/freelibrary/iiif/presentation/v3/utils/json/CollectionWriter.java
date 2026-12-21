package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.net.URI;
import java.util.List;

/**
 * Writes a collection, with its fields in a fixed order, using only the public model API.
 */
final class CollectionWriter {

    /** The JSON key of the manifest-level services. */
    private static final String SERVICES = "services";

    /** The JSON key of the navigation place. */
    private static final String NAV_PLACE = "navPlace";

    /** The number of contexts that a collection writes as a single string rather than an array. */
    private static final int SINGLE_CONTEXT = 1;

    /** The adapter's JSON builder, used to find the adapters for the values in a collection. */
    private final Jsonb myJsonb;

    /**
     * Creates a collection writer.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a collection
     */
    CollectionWriter(final Jsonb aJsonb) {
        myJsonb = aJsonb;
    }

    /**
     * Writes a collection.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    void write(final JsonWriter aWriter, final Collection aCollection) {
        writeCollection(aWriter, aCollection, true);
    }

    /**
     * Writes a collection embedded in a {@code partOf} value, which omits its {@code @context}.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    void writeEmbedded(final JsonWriter aWriter, final Collection aCollection) {
        writeCollection(aWriter, aCollection, false);
    }

    /**
     * Writes a collection, optionally with its contexts.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     * @param aWithContext Whether to write the collection's contexts
     */
    private void writeCollection(final JsonWriter aWriter, final Collection aCollection, final boolean aWithContext) {
        aWriter.beginObject();

        if (aWithContext) {
            writeContexts(aWriter, aCollection);
        }

        aWriter.name(JsonKeys.ID);
        aWriter.value(aCollection.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.COLLECTION);
        ContentResourceWriter.writeLabelAndLinks(myJsonb, aWriter, aCollection);
        ContentResourceWriter.writeProviders(myJsonb, aWriter, aCollection);
        writeDirection(aWriter, aCollection);
        writeNavigation(aWriter, aCollection);
        writeCanvases(aWriter, aCollection);
        writeItems(aWriter, aCollection);
        ContentResourceWriter.writeServices(myJsonb, aWriter, aCollection);
        writeServices(aWriter, aCollection);
        writeAnnotations(aWriter, aCollection);
        aWriter.endObject();
    }

    /**
     * Writes the contexts of a collection. A single context is written as a string, several as an array.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private static void writeContexts(final JsonWriter aWriter, final Collection aCollection) {
        final List<URI> contexts = aCollection.getContexts();

        if (contexts.size() == SINGLE_CONTEXT) {
            aWriter.name(JsonKeys.CONTEXT);
            aWriter.value(contexts.getFirst().toString());
        } else if (!contexts.isEmpty()) {
            aWriter.name(JsonKeys.CONTEXT);
            aWriter.beginArray();

            for (final URI context : contexts) {
                aWriter.value(context.toString());
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the viewing direction of a collection, if it has one.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private static void writeDirection(final JsonWriter aWriter, final Collection aCollection) {
        aCollection.getViewingDirection().ifPresent(direction -> {
            aWriter.name(JsonKeys.VIEWING_DIRECTION);
            aWriter.value(direction.label());
        });
    }

    /**
     * Writes the navigation date and place of a collection, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private static void writeNavigation(final JsonWriter aWriter, final Collection aCollection) {
        aCollection.getNavDate().ifPresent(navDate -> {
            aWriter.name(JsonKeys.NAV_DATE);
            aWriter.value(navDate.getString());
        });

        aCollection.getNavPlace().ifPresent(navPlace -> {
            aWriter.name(NAV_PLACE);
            NavPlaceAdapter.write(aWriter, navPlace);
        });
    }

    /**
     * Writes the placeholder and accompanying canvases of a collection, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private void writeCanvases(final JsonWriter aWriter, final Collection aCollection) {
        aCollection.getPlaceholderCanvas().ifPresent(canvas -> {
            aWriter.name(JsonKeys.PLACEHOLDER_CANVAS);
            myJsonb.adapter(PlaceholderCanvas.class).toJson(aWriter, canvas);
        });

        aCollection.getAccompanyingCanvas().ifPresent(canvas -> {
            aWriter.name(JsonKeys.ACCOMPANYING_CANVAS);
            myJsonb.adapter(AccompanyingCanvas.class).toJson(aWriter, canvas);
        });
    }

    /**
     * Writes the items of a collection, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private void writeItems(final JsonWriter aWriter, final Collection aCollection) {
        if (aCollection.getItems().isEmpty()) {
            return;
        }

        aWriter.name(JsonKeys.ITEMS);
        aWriter.beginArray();

        for (final Collection.Item item : aCollection.getItems()) {
            writeItem(aWriter, item);
        }

        aWriter.endArray();
    }

    /**
     * Writes one collection item, with its fields in this order: id, type, label, thumbnail, navDate, navPlace.
     *
     * @param aWriter The JSON writer
     * @param aItem The collection item
     */
    void writeItem(final JsonWriter aWriter, final Collection.Item aItem) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aItem.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aItem.getType());

        aItem.getLabel().ifPresent(label -> {
            aWriter.name(JsonKeys.LABEL);
            myJsonb.adapter(Label.class).toJson(aWriter, label);
        });

        writeThumbnails(myJsonb, aWriter, aItem.getThumbnails());

        aItem.getNavDate().ifPresent(navDate -> {
            aWriter.name(JsonKeys.NAV_DATE);
            aWriter.value(navDate.getString());
        });

        aItem.getNavPlace().ifPresent(navPlace -> {
            aWriter.name(NAV_PLACE);
            NavPlaceAdapter.write(aWriter, navPlace);
        });

        aWriter.endObject();
    }

    /**
     * Writes the thumbnails of a collection item, if there are any.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aThumbnails The thumbnails
     */
    private static void writeThumbnails(final Jsonb aJsonb, final JsonWriter aWriter,
      final List<ContentResource<?>> aThumbnails) {
        if (!aThumbnails.isEmpty()) {
            aWriter.name(JsonKeys.THUMBNAIL);
            aWriter.beginArray();

            for (final ContentResource<?> thumbnail : aThumbnails) {
                ContentResources.write(aJsonb, aWriter, thumbnail);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the manifest-level services of a collection, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private static void writeServices(final JsonWriter aWriter, final Collection aCollection) {
        if (!aCollection.getServiceDefinitions().isEmpty()) {
            aWriter.name(SERVICES);
            aWriter.beginArray();

            for (final Service service : aCollection.getServiceDefinitions()) {
                ServiceWriter.write(aWriter, service);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the annotation pages of a collection, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aCollection The collection
     */
    private void writeAnnotations(final JsonWriter aWriter, final Collection aCollection) {
        if (!aCollection.getAnnotations().isEmpty()) {
            aWriter.name(JsonKeys.ANNOTATIONS);
            aWriter.beginArray();

            for (final AnnotationPage<WebAnnotation> page : aCollection.getAnnotations()) {
                myJsonb.adapter(AnnotationPage.class).toJson(aWriter, page);
            }

            aWriter.endArray();
        }
    }
}
