package info.freelibrary.iiif.presentation.v3.jsonb;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.AbstractCanvas;
import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.NavDate;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.CanvasBehavior;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;

/**
 * An avaje adapter for canvases, using only the public model API. The canvas is read as a tree, and its annotation
 * pages go through the annotation page adapter. Supplementing pages are kept apart from other annotation pages, as the
 * model does.
 *
 * @param <T> The canvas class
 */
public final class CanvasAdapter<T extends AbstractCanvas<T>> implements JsonAdapter<T> {

    /** The Jsonb instance that supplies the nested adapters. */
    private final Jsonb myJsonb;

    /** The factory that creates a canvas of the adapter's class from its ID. */
    private final Function<String, T> myFactory;

    /**
     * Creates a canvas adapter.
     *
     * @param aJsonb The Jsonb instance that supplies the nested adapters
     * @param aFactory The factory that creates a canvas from its ID
     */
    public CanvasAdapter(final Jsonb aJsonb, final Function<String, T> aFactory) {
        myJsonb = aJsonb;
        myFactory = aFactory;
    }

    /**
     * Reads a canvas from the stream.
     *
     * @param aReader The JSON reader
     * @return The canvas
     * @throws IllegalArgumentException If the canvas has no ID or has an unknown behavior
     */
    @Override
    public T fromJson(final JsonReader aReader) {
        final JsonNode node = JacksonBridgeAdapter.readTree(aReader);
        final T canvas = myFactory.apply(checkedID(node));

        applyDimensions(canvas, node);
        applyNavigation(canvas, node);
        applyPages(canvas, node);
        applyCanvasOnly(canvas, node);
        ContentResourceFactory.applyShared(canvas, node, CanvasBehavior::fromLabel);

        return canvas;
    }

    /**
     * Writes a canvas to the stream.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     * @throws IllegalArgumentException If the canvas has no type
     */
    @Override
    public void toJson(final JsonWriter aWriter, final T aCanvas) {
        writeCanvas(aWriter, aCanvas, true);
    }

    /**
     * Writes a canvas embedded in a range. Jackson omits empty items for these canvases, so the items are only written
     * when there are painting pages.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     * @throws IllegalArgumentException If the canvas has no type
     */
    void writeEmbedded(final JsonWriter aWriter, final T aCanvas) {
        writeCanvas(aWriter, aCanvas, !aCanvas.getPaintingPages().isEmpty());
    }

    /**
     * Writes a canvas, with its items written when requested.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     * @param aWriteItems Whether the items are written, even when empty
     * @throws IllegalArgumentException If the canvas has no type
     */
    private void writeCanvas(final JsonWriter aWriter, final T aCanvas, final boolean aWriteItems) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aCanvas.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aCanvas.getType().orElseThrow(
                () -> new IllegalArgumentException("Canvas has no type: " + aCanvas.getID())));

        writeDimensions(aWriter, aCanvas);
        ContentResourceWriter.writeShared(aWriter, aCanvas);
        writeNavigation(aWriter, aCanvas);
        writeCanvasOnly(aWriter, aCanvas);

        if (aWriteItems) {
            writeItems(aWriter, aCanvas);
        }

        writeAnnotations(aWriter, aCanvas);

        aWriter.endObject();
    }

    /**
     * Checks that a canvas tree has an ID.
     *
     * @param aNode The canvas tree
     * @return The ID
     * @throws IllegalArgumentException If the canvas has no ID
     */
    private static String checkedID(final JsonNode aNode) {
        if (!aNode.has(JsonKeys.ID)) {
            throw new IllegalArgumentException("A canvas requires an ID");
        }

        return aNode.get(JsonKeys.ID).asText();
    }

    /**
     * Sets the width, height and duration, when they are valid.
     *
     * @param aCanvas The canvas
     * @param aNode The canvas tree
     */
    private static void applyDimensions(final AbstractCanvas<?> aCanvas, final JsonNode aNode) {
        final JsonNode width = aNode.get(JsonKeys.WIDTH);
        final JsonNode height = aNode.get(JsonKeys.HEIGHT);
        final JsonNode duration = aNode.get(JsonKeys.DURATION);

        if (isPresent(width) && isPresent(height) && width.asInt() > 0 && height.asInt() > 0) {
            aCanvas.setWidthHeight(width.asInt(), height.asInt());
        }

        if (isPresent(duration) && duration.asDouble() > 0) {
            aCanvas.setDuration(duration.asDouble());
        }
    }

    /**
     * Reads the placeholder and accompanying canvases, which only the {@link Canvas} class has.
     *
     * @param aCanvas The canvas
     * @param aNode The canvas tree
     */
    private void applyCanvasOnly(final AbstractCanvas<?> aCanvas, final JsonNode aNode) {
        if (!(aCanvas instanceof Canvas canvas)) {
            return;
        }

        if (isPresent(aNode.get(JsonKeys.PLACEHOLDER_CANVAS))) {
            canvas.setPlaceholderCanvas(myJsonb.type(PlaceholderCanvas.class)
                    .fromJson(aNode.get(JsonKeys.PLACEHOLDER_CANVAS).toString()));
        }

        if (isPresent(aNode.get(JsonKeys.ACCOMPANYING_CANVAS))) {
            canvas.setAccompanyingCanvas(myJsonb.type(AccompanyingCanvas.class)
                    .fromJson(aNode.get(JsonKeys.ACCOMPANYING_CANVAS).toString()));
        }
    }

    /**
     * Writes the placeholder and accompanying canvases, which only the {@link Canvas} class has.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     */
    private void writeCanvasOnly(final JsonWriter aWriter, final AbstractCanvas<?> aCanvas) {
        if (!(aCanvas instanceof Canvas canvas)) {
            return;
        }

        canvas.getPlaceholderCanvas().ifPresent(placeholder -> {
            aWriter.name(JsonKeys.PLACEHOLDER_CANVAS);
            myJsonb.adapter(PlaceholderCanvas.class).toJson(aWriter, placeholder);
        });

        canvas.getAccompanyingCanvas().ifPresent(accompanying -> {
            aWriter.name(JsonKeys.ACCOMPANYING_CANVAS);
            myJsonb.adapter(AccompanyingCanvas.class).toJson(aWriter, accompanying);
        });
    }

    /**
     * Writes the painting pages of a canvas. Canvases always write their items, even when empty, as Jackson does.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private void writeItems(final JsonWriter aWriter, final AbstractCanvas<?> aCanvas) {
        final JsonAdapter<AnnotationPage> adapter = myJsonb.adapter(AnnotationPage.class);

        aWriter.name(JsonKeys.ITEMS);
        aWriter.beginArray();

        for (final AnnotationPage<?> page : aCanvas.getPaintingPages()) {
            adapter.toJson(aWriter, page);
        }

        aWriter.endArray();
    }

    /**
     * Sets the navigation date and place of a canvas.
     *
     * @param aCanvas The canvas
     * @param aNode The canvas tree
     */
    private static void applyNavigation(final AbstractCanvas<?> aCanvas, final JsonNode aNode) {
        final JsonNode navDate = aNode.get(JsonKeys.NAV_DATE);
        final JsonNode navPlace = aNode.get(JsonKeys.NAV_PLACE);

        if (isPresent(navDate)) {
            aCanvas.setNavDate(new NavDate(ZonedDateTime.parse(navDate.asText())));
        }

        if (isPresent(navPlace)) {
            aCanvas.setNavPlace(NavPlaceAdapter.fromTree(navPlace));
        }
    }

    /**
     * Reads the painting pages and the annotation pages of a canvas. A page whose annotations are all supplementing
     * annotations is kept as a supplementing page, as the model does.
     *
     * @param aCanvas The canvas
     * @param aNode The canvas tree
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private void applyPages(final AbstractCanvas<?> aCanvas, final JsonNode aNode) {
        final List<AnnotationPage<PaintingAnnotation>> paintingPages = new ArrayList<>();
        final List<AnnotationPage<SupplementingAnnotation>> supplementingPages = new ArrayList<>();
        final List<AnnotationPage<WebAnnotation>> webPages = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode.get(JsonKeys.ITEMS))) {
            paintingPages.add(myJsonb.type(AnnotationPage.class).fromJson(item.toString()));
        }

        for (final JsonNode item : ContentResourceFactory.elements(aNode.get(JsonKeys.ANNOTATIONS))) {
            final AnnotationPage<?> page = myJsonb.type(AnnotationPage.class).fromJson(item.toString());

            if (isSupplementing(page)) {
                supplementingPages.add((AnnotationPage<SupplementingAnnotation>) page);
            } else {
                webPages.add((AnnotationPage<WebAnnotation>) page);
            }
        }

        aCanvas.setPaintingPages(paintingPages);
        aCanvas.setSupplementingPages(supplementingPages);
        aCanvas.setWebAnnotations(webPages);
    }

    /**
     * Checks whether every annotation on a page is a supplementing annotation, as the model does.
     *
     * @param aPage The page
     * @return {@code true} if the page holds only supplementing annotations
     */
    private static boolean isSupplementing(final AnnotationPage<?> aPage) {
        return aPage.getAnnotations().stream().allMatch(SupplementingAnnotation.class::isInstance);
    }

    /**
     * Checks whether a node is present and not JSON null.
     *
     * @param aNode The node, which may be {@code null}
     * @return {@code true} if the node holds a value
     */
    private static boolean isPresent(final JsonNode aNode) {
        return aNode != null && !aNode.isNull();
    }


    /**
     * Writes the height, width and duration, omitting zero values.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     */
    private static void writeDimensions(final JsonWriter aWriter, final AbstractCanvas<?> aCanvas) {
        if (aCanvas.getHeight() > 0) {
            aWriter.name(JsonKeys.HEIGHT);
            aWriter.value(aCanvas.getHeight());
        }

        if (aCanvas.getWidth() > 0) {
            aWriter.name(JsonKeys.WIDTH);
            aWriter.value(aCanvas.getWidth());
        }

        if (aCanvas.getDuration() > 0) {
            aWriter.name(JsonKeys.DURATION);
            aWriter.value(Double.parseDouble(Float.toString(aCanvas.getDuration())));
        }
    }

    /**
     * Writes the navigation date and place, if they are set.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     */
    private static void writeNavigation(final JsonWriter aWriter, final AbstractCanvas<?> aCanvas) {
        aCanvas.getNavDate().ifPresent(navDate -> {
            aWriter.name(JsonKeys.NAV_DATE);
            aWriter.value(navDate.getString());
        });

        aCanvas.getNavPlace().ifPresent(navPlace -> {
            aWriter.name(JsonKeys.NAV_PLACE);
            NavPlaceAdapter.write(aWriter, navPlace);
        });
    }

    /**
     * Writes the supplementing pages and the other annotation pages of a canvas.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The canvas
     */
    private void writeAnnotations(final JsonWriter aWriter, final AbstractCanvas<?> aCanvas) {
        final List<AnnotationPage<?>> pages = new ArrayList<>();

        pages.addAll(aCanvas.getSupplementingPages());
        pages.addAll(aCanvas.getWebAnnotations());
        writePages(aWriter, JsonKeys.ANNOTATIONS, pages);
    }

    /**
     * Writes a named array of annotation pages, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aName The JSON name of the array
     * @param aPages The pages
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    private void writePages(final JsonWriter aWriter, final String aName,
            final List<? extends AnnotationPage<?>> aPages) {
        if (aPages.isEmpty()) {
            return;
        }

        final JsonAdapter<AnnotationPage> adapter = myJsonb.adapter(AnnotationPage.class);

        aWriter.name(aName);
        aWriter.beginArray();

        for (final AnnotationPage<?> page : aPages) {
            adapter.toJson(aWriter, page);
        }

        aWriter.endArray();
    }
}
