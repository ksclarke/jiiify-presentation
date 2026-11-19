package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;

import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.ContextList;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;

/**
 * An avaje adapter for annotation pages. Items and the next and previous pages are streamed; the remaining fields are
 * read into a tree and applied once the page is complete.
 */
public final class AnnotationPageAdapter implements JsonAdapter<AnnotationPage<?>> {

    /** The adapter for the annotations on a page. */
    private final AnnotationAdapter myAnnotationAdapter;

    /** Whether the next and previous pages are written as URI strings. */
    private final boolean myUseURIs;

    /**
     * Creates an annotation page adapter.
     *
     * @param aJsonb The Jsonb instance that supplies the nested adapters
     * @param aUseURIs Whether the next and previous pages are written as URI strings
     */
    public AnnotationPageAdapter(final Jsonb aJsonb, final boolean aUseURIs) {
        myAnnotationAdapter = new AnnotationAdapter(aJsonb);
        myUseURIs = aUseURIs;
    }

    /**
     * Reads an annotation page from the stream.
     *
     * @param aReader The JSON reader
     * @return The annotation page
     * @throws IllegalArgumentException If the page has no ID or is not an annotation page
     */
    @Override
    public AnnotationPage<?> fromJson(final JsonReader aReader) {
        final JsonNode node = JacksonBridgeAdapter.readTree(aReader);
        final ObjectNode shared = JsonNodeFactory.instance.objectNode();
        final List<Annotation<?>> items = new ArrayList<>();
        AnnotationPage<?> next = null;
        AnnotationPage<?> previous = null;

        for (final JsonNode element : ContentResourceFactory.elements(node.get(JsonKeys.ITEMS))) {
            items.add(ContentResourceFactory.JSONB.type(Annotation.class).fromJson(element.toString()));
        }

        if (node.has(JsonKeys.NEXT)) {
            next = readPage(node.get(JsonKeys.NEXT));
        }

        if (node.has(JsonKeys.PREV)) {
            previous = readPage(node.get(JsonKeys.PREV));
        }

        node.fields().forEachRemaining(field -> {
            if (!JsonKeys.ITEMS.equals(field.getKey()) && !JsonKeys.NEXT.equals(field.getKey())
                    && !JsonKeys.PREV.equals(field.getKey()) && !field.getValue().isNull()) {
                shared.set(field.getKey(), field.getValue());
            }
        });

        return build(shared, items, next, previous);
    }

    /**
     * Writes an annotation page to the stream.
     *
     * @param aWriter The JSON writer
     * @param aPage The annotation page
     * @throws IllegalArgumentException If the page has no type
     */
    @Override
    public void toJson(final JsonWriter aWriter, final AnnotationPage<?> aPage) {
        aWriter.beginObject();

        if (aPage.hasExternalContext()) {
            aWriter.name(JsonKeys.CONTEXT);
            aWriter.value(ContextList.PRESENTATION_CONTEXT_URI.toString());
        }

        aWriter.name(JsonKeys.ID);
        aWriter.value(aPage.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aPage.getType().orElseThrow(
                () -> new IllegalArgumentException("Annotation page has no type: " + aPage.getID())));

        ContentResourceWriter.writeShared(aWriter, aPage);

        if (!aPage.getAnnotations().isEmpty()) {
            aWriter.name(JsonKeys.ITEMS);
            aWriter.beginArray();

            for (final Annotation<?> annotation : aPage.getAnnotations()) {
                myAnnotationAdapter.toJson(aWriter, annotation);
            }

            aWriter.endArray();
        }

        writePage(aWriter, JsonKeys.NEXT, aPage.getNextPage());
        writePage(aWriter, JsonKeys.PREV, aPage.getPrevPage());

        aWriter.endObject();
    }

    /**
     * Builds the annotation page from the values that were read.
     *
     * @param aShared The remaining fields of the page, as a tree
     * @param aItems The annotations on the page
     * @param aNext The next page, which may be {@code null}
     * @param aPrevious The previous page, which may be {@code null}
     * @return The annotation page
     * @throws IllegalArgumentException If the page has no ID or is not an annotation page
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private static AnnotationPage<?> build(final ObjectNode aShared, final List<Annotation<?>> aItems,
            final AnnotationPage<?> aNext, final AnnotationPage<?> aPrevious) {
        final AnnotationPage<?> page = new AnnotationPage<>(checkedID(aShared));

        if (isPresentationContext(aShared.get(JsonKeys.CONTEXT))) {
            page.setExternalContext();
        }

        if (!aItems.isEmpty()) {
            ((AnnotationPage) page).setAnnotations(aItems);
        }

        if (aNext != null) {
            page.setNextPage(aNext);
        }

        if (aPrevious != null) {
            page.setPrevPage(aPrevious);
        }

        ContentResourceFactory.applyShared(page, aShared);

        return page;
    }

    /**
     * Gets the ID of the page, checking that it is present and that the type is an annotation page.
     *
     * @param aShared The remaining fields of the page, as a tree
     * @return The ID of the page
     * @throws IllegalArgumentException If the page has no ID or is not an annotation page
     */
    private static String checkedID(final ObjectNode aShared) {
        final JsonNode id = aShared.get(JsonKeys.ID);
        final JsonNode type = aShared.get(JsonKeys.TYPE);

        if (id == null) {
            throw new IllegalArgumentException("An annotation page requires an ID");
        }

        if (type != null && !ResourceTypes.ANNOTATION_PAGE.equals(type.asText())) {
            throw new IllegalArgumentException("Expected an annotation page but found: " + type.asText());
        }

        return id.asText();
    }

    /**
     * Checks whether a context value, which may be a single value or an array, includes the presentation context.
     *
     * @param aNode The context value, which may be {@code null}
     * @return {@code true} if the presentation context is present
     */
    private static boolean isPresentationContext(final JsonNode aNode) {
        final String uri = ContextList.PRESENTATION_CONTEXT_URI.toString();
        boolean found = false;

        for (final JsonNode item : ContentResourceFactory.elements(aNode)) {
            found = found || uri.equalsIgnoreCase(item.asText());
        }

        return found;
    }

    /**
     * Reads a next or previous page, which may be an embedded page or a URI.
     *
     * @param aNode The page value, an object or a string
     * @return The page, or {@code null} if the value is JSON null
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private AnnotationPage<?> readPage(final JsonNode aNode) {
        final AnnotationPage<?> page;

        if (aNode.isObject()) {
            page = ContentResourceFactory.JSONB.type(AnnotationPage.class).fromJson(aNode.toString());
        } else if (aNode.isNull()) {
            page = null;
        } else {
            page = new AnnotationPage(aNode.asText());
        }

        return page;
    }

    /**
     * Writes a next or previous page, as a URI string when URIs are requested.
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
                toJson(aWriter, page);
            }
        });
    }
}
