package info.freelibrary.iiif.presentation.v3.jsonb;

import info.freelibrary.iiif.presentation.v3.AnnotationCollection;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.ViewingDirection;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ResourceBehavior;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.util.Optional;

/**
 * An avaje adapter for annotation collections, using only the public model API. The collection is read as a tree and
 * its first and last pages are read through the annotation page adapter.
 */
public final class AnnotationCollectionAdapter implements JsonAdapter<AnnotationCollection> {

    /** The totals that are written only when they are greater than this value, as Jackson does. */
    private static final int MIN_TOTAL = 1;

    /** The JSON builder, used to find the adapters for the values in an annotation collection. */
    private final Jsonb myJsonb;

    /** Whether the first and last pages are written as URI strings. */
    private final boolean myUseURIs;

    /**
     * Creates an annotation collection adapter.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in an annotation collection
     * @param aUseURIs Whether the first and last pages are written as URI strings
     */
    public AnnotationCollectionAdapter(final Jsonb aJsonb, final boolean aUseURIs) {
        myJsonb = aJsonb;
        myUseURIs = aUseURIs;
    }

    @Override
    public AnnotationCollection fromJson(final JsonReader aReader) {
        return read(JsonTrees.read(aReader));
    }

    @Override
    public void toJson(final JsonWriter aWriter, final AnnotationCollection aCollection) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aCollection.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.ANNOTATION_COLLECTION);
        ContentResourceWriter.writeLabelAndLinks(myJsonb, aWriter, aCollection);
        ContentResourceWriter.writeProviders(myJsonb, aWriter, aCollection);
        ContentResourceWriter.writeServices(myJsonb, aWriter, aCollection);
        writePage(aWriter, JsonKeys.FIRST, aCollection.<WebAnnotation>getFirstPage());
        writePage(aWriter, JsonKeys.LAST, aCollection.<WebAnnotation>getLastPage());

        if (aCollection.getTotal() > MIN_TOTAL) {
            aWriter.name(JsonKeys.TOTAL);
            aWriter.value(aCollection.getTotal());
        }

        aCollection.getViewingDirection().ifPresent(direction -> {
            aWriter.name(JsonKeys.VIEWING_DIRECTION);
            aWriter.value(direction.label());
        });

        aWriter.endObject();
    }

    /**
     * Builds an annotation collection from its tree.
     *
     * @param aNode The annotation collection tree
     * @return The annotation collection
     * @throws IllegalArgumentException If the collection has no ID or label, or is not an annotation collection
     */
    private AnnotationCollection read(final JsonTree aNode) {
        final AnnotationCollection collection = new AnnotationCollection(checkedID(aNode), label(aNode));

        ContentLinks.applyLabelAndLinks(myJsonb, collection, aNode, ResourceBehavior::fromLabel);
        ContentBridged.applyProviders(myJsonb, collection, aNode);
        ContentBridged.applyServices(collection, aNode);

        if (ContentResourceFactory.has(aNode.get(JsonKeys.TOTAL))) {
            collection.setTotal(aNode.get(JsonKeys.TOTAL).asInt());
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.VIEWING_DIRECTION))) {
            ViewingDirection.fromLabel(aNode.get(JsonKeys.VIEWING_DIRECTION).asText())
                    .ifPresent(collection::setViewingDirection);
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.FIRST))) {
            collection.setFirstPage(readPage(aNode.get(JsonKeys.FIRST)));
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.LAST))) {
            collection.setLastPage(readPage(aNode.get(JsonKeys.LAST)));
        }

        return collection;
    }

    /**
     * Gets the ID of an annotation collection, checking that it is present and that the type is correct.
     *
     * @param aNode The annotation collection tree
     * @return The ID of the collection
     * @throws IllegalArgumentException If the collection has no ID or is not an annotation collection
     */
    private static String checkedID(final JsonTree aNode) {
        final JsonTree type = aNode.get(JsonKeys.TYPE);

        if (!ContentResourceFactory.has(aNode.get(JsonKeys.ID))) {
            throw new IllegalArgumentException("An annotation collection requires an ID");
        }

        if (type != null && !ResourceTypes.ANNOTATION_COLLECTION.equals(type.asText())) {
            throw new IllegalArgumentException("Expected an annotation collection but found: " + type.asText());
        }

        return aNode.get(JsonKeys.ID).asText();
    }

    /**
     * Reads the label of an annotation collection, which must be present.
     *
     * @param aNode The annotation collection tree
     * @return The label
     * @throws IllegalArgumentException If the collection has no label
     */
    private Label label(final JsonTree aNode) {
        if (!ContentResourceFactory.has(aNode.get(JsonKeys.LABEL))) {
            throw new IllegalArgumentException("An annotation collection requires a label");
        }

        return JsonTrees.bind(myJsonb, Label.class, aNode.get(JsonKeys.LABEL));
    }

    /**
     * Reads a first or last page, which may be an embedded page or a URI.
     *
     * @param aNode The page value, an object or a string
     * @return The annotation page
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private AnnotationPage<?> readPage(final JsonTree aNode) {
        final AnnotationPage<?> page;

        if (aNode.isObject()) {
            page = JsonTrees.bind(myJsonb, AnnotationPage.class, aNode);
        } else {
            page = new AnnotationPage(aNode.asText());
        }

        return page;
    }

    /**
     * Writes a first or last page, as a URI string when URIs are requested.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aPage The optional page
     */
    private void writePage(final JsonWriter aWriter, final String aName,
            final Optional<? extends AnnotationPage<?>> aPage) {
        aPage.ifPresent(page -> {
            aWriter.name(aName);

            if (myUseURIs) {
                aWriter.value(page.getID());
            } else {
                myJsonb.adapter(AnnotationPage.class).toJson(aWriter, page);
            }
        });
    }
}
