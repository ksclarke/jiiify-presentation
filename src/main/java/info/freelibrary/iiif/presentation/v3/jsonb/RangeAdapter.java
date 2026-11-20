package info.freelibrary.iiif.presentation.v3.jsonb;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.SupplementaryAnnotations;
import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.NavDate;
import info.freelibrary.iiif.presentation.v3.properties.Start;
import info.freelibrary.iiif.presentation.v3.properties.ViewingDirection;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.RangeBehavior;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * An avaje adapter for a range (a manifest's structure), using only the public model API. A range is read as a tree,
 * as the manifest and canvas adapters are, and its items are dispatched on their type.
 */
public final class RangeAdapter implements JsonAdapter<Range> {

    /** The JSON key of a range's items. */
    private static final String ITEMS = "items";

    /** The JSON key of a range's supplementary annotations. */
    private static final String SUPPLEMENTARY = "supplementary";

    /** The JSON key of a range's navigation place. */
    private static final String NAV_PLACE = "navPlace";

    /** The avaje JSON configuration. */
    private final Jsonb myJsonb;

    /** The adapter for the canvases a range refers to. */
    private final CanvasAdapter<Canvas> myCanvasAdapter;

    /**
     * Creates a range adapter.
     *
     * @param aJsonb The avaje JSON configuration
     */
    public RangeAdapter(final Jsonb aJsonb) {
        myJsonb = aJsonb;
        myCanvasAdapter = new CanvasAdapter<>(aJsonb, Canvas::new);
    }

    /**
     * Reads a range from the stream.
     *
     * @param aReader The JSON reader
     * @return The range
     * @throws IllegalArgumentException If the range has no ID, or an item has an unknown type
     */
    @Override
    public Range fromJson(final JsonReader aReader) {
        return fromTree(JacksonBridgeAdapter.readTree(aReader));
    }

    /**
     * Writes a range to the stream.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    @Override
    public void toJson(final JsonWriter aWriter, final Range aRange) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aRange.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.RANGE);
        ContentResourceWriter.writeLabelAndLinks(aWriter, aRange);
        ContentResourceWriter.writeProviders(aWriter, aRange);
        writeStart(aWriter, aRange);
        writeDirection(aWriter, aRange);
        writeItems(aWriter, aRange);
        writeSupplementary(aWriter, aRange);
        writeCanvases(aWriter, aRange);
        writeNavigation(aWriter, aRange);
        aWriter.endObject();
    }

    /**
     * Builds a range from its tree.
     *
     * @param aNode The range tree
     * @return The range
     * @throws IllegalArgumentException If the range has no ID, or an item has an unknown type
     */
    Range fromTree(final JsonNode aNode) {
        if (!aNode.has(JsonKeys.ID)) {
            throw new IllegalArgumentException("A range requires an ID");
        }

        final String id = aNode.get(JsonKeys.ID).asText();
        final Range range = ContentResourceFactory.has(aNode.get(JsonKeys.LABEL))
                ? new Range(id, myJsonb.type(Label.class).fromJson(aNode.get(JsonKeys.LABEL).toString()))
                : new Range(id);

        ContentLinks.applyLabelAndLinks(range, aNode, RangeBehavior::fromLabel);
        ContentBridged.applyProviders(range, aNode);
        applyStart(range, aNode.get(JsonKeys.START));
        applyDirection(range, aNode.get(JsonKeys.VIEWING_DIRECTION));
        applyItems(range, aNode.get(ITEMS));
        applySupplementary(range, aNode.get(SUPPLEMENTARY));
        applyCanvases(range, aNode);
        applyNavigation(range, aNode);

        return range;
    }

    /**
     * Sets the start of a range, if it has one.
     *
     * @param aRange The range
     * @param aNode The start node, which may be {@code null}
     */
    private void applyStart(final Range aRange, final JsonNode aNode) {
        if (ContentResourceFactory.has(aNode)) {
            aRange.setStart(myJsonb.type(Start.class).fromJson(aNode.toString()));
        }
    }

    /**
     * Sets the viewing direction of a range, if it has one.
     *
     * @param aRange The range
     * @param aNode The viewing direction node, which may be {@code null}
     */
    private static void applyDirection(final Range aRange, final JsonNode aNode) {
        if (ContentResourceFactory.has(aNode)) {
            ViewingDirection.fromLabel(aNode.asText()).ifPresent(aRange::setViewingDirection);
        }
    }

    /**
     * Sets the items of a range, dispatching each on its type.
     *
     * @param aRange The range
     * @param aNode The items node, which may be {@code null}
     * @throws IllegalArgumentException If an item has an unknown type
     */
    private void applyItems(final Range aRange, final JsonNode aNode) {
        final List<Range.Item> items = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode)) {
            items.add(toItem(item));
        }

        if (!items.isEmpty()) {
            aRange.setItems(items);
        }
    }

    /**
     * Converts one range item, dispatching on its type.
     *
     * @param aNode The item tree
     * @return The range item
     * @throws IllegalArgumentException If the item has an unknown type
     */
    private Range.Item toItem(final JsonNode aNode) {
        final String type = aNode.path(JsonKeys.TYPE).asText();

        return switch (type) {
            case ResourceTypes.RANGE -> new Range.Item(fromTree(aNode));
            case ResourceTypes.CANVAS -> new Range.Item(myJsonb.type(Canvas.class).fromJson(aNode.toString()), true);
            case ResourceTypes.SPECIFIC_RESOURCE -> new Range.Item((SpecificResource) myJsonb.type(Target.class)
                    .fromJson(aNode.toString()));
            default -> throw new IllegalArgumentException("Unknown range item type: " + type);
        };
    }

    /**
     * Sets the supplementary annotations of a range, if it has them.
     *
     * @param aRange The range
     * @param aNode The supplementary node, which may be {@code null}
     */
    private static void applySupplementary(final Range aRange, final JsonNode aNode) {
        if (ContentResourceFactory.has(aNode)) {
            aRange.setSupplementaryAnnotations(new SupplementaryAnnotations(aNode.get(JsonKeys.ID).asText()));
        }
    }

    /**
     * Sets the placeholder and accompanying canvases of a range.
     *
     * @param aRange The range
     * @param aNode The range tree
     */
    private void applyCanvases(final Range aRange, final JsonNode aNode) {
        if (ContentResourceFactory.has(aNode.get(JsonKeys.PLACEHOLDER_CANVAS))) {
            aRange.setPlaceholderCanvas(myJsonb.type(PlaceholderCanvas.class)
                    .fromJson(aNode.get(JsonKeys.PLACEHOLDER_CANVAS).toString()));
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.ACCOMPANYING_CANVAS))) {
            aRange.setAccompanyingCanvas(myJsonb.type(AccompanyingCanvas.class)
                    .fromJson(aNode.get(JsonKeys.ACCOMPANYING_CANVAS).toString()));
        }
    }

    /**
     * Sets the navigation date and place of a range, if it has them.
     *
     * @param aRange The range
     * @param aNode The range tree
     */
    private static void applyNavigation(final Range aRange, final JsonNode aNode) {
        final JsonNode navDate = aNode.get(JsonKeys.NAV_DATE);
        final JsonNode navPlace = aNode.get(NAV_PLACE);

        if (ContentResourceFactory.has(navDate)) {
            aRange.setNavDate(new NavDate(ZonedDateTime.parse(navDate.asText())));
        }

        if (ContentResourceFactory.has(navPlace)) {
            aRange.setNavPlace(NavPlaceAdapter.fromTree(navPlace));
        }
    }

    /**
     * Writes the start of a range, if it has one.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    private void writeStart(final JsonWriter aWriter, final Range aRange) {
        aRange.getStart().ifPresent(start -> {
            aWriter.name(JsonKeys.START);
            myJsonb.adapter(Start.class).toJson(aWriter, start);
        });
    }

    /**
     * Writes the viewing direction of a range, if it has one.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    private static void writeDirection(final JsonWriter aWriter, final Range aRange) {
        aRange.getViewingDirection().ifPresent(direction -> {
            aWriter.name(JsonKeys.VIEWING_DIRECTION);
            aWriter.value(direction.label());
        });
    }

    /**
     * Writes the items of a range, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    private void writeItems(final JsonWriter aWriter, final Range aRange) {
        if (aRange.getItems().isEmpty()) {
            return;
        }

        aWriter.name(ITEMS);
        aWriter.beginArray();

        for (final Range.Item item : aRange.getItems()) {
            writeItem(aWriter, item.getResource());
        }

        aWriter.endArray();
    }

    /**
     * Writes one range item, dispatching on the type of the resource it refers to.
     *
     * @param aWriter The JSON writer
     * @param aResource The resource the item refers to
     */
    private void writeItem(final JsonWriter aWriter, final Object aResource) {
        if (aResource instanceof Range range) {
            myJsonb.adapter(Range.class).toJson(aWriter, range);
        } else if (aResource instanceof Canvas canvas) {
            myCanvasAdapter.writeEmbedded(aWriter, canvas);
        } else {
            myJsonb.adapter(Target.class).toJson(aWriter, (SpecificResource) aResource);
        }
    }

    /**
     * Writes the supplementary annotations of a range, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    private static void writeSupplementary(final JsonWriter aWriter, final Range aRange) {
        aRange.getSupplementaryAnnotations().ifPresent(supplementary -> {
            aWriter.name(SUPPLEMENTARY);
            aWriter.beginObject();
            aWriter.name(JsonKeys.ID);
            aWriter.value(supplementary.getID());
            aWriter.name(JsonKeys.TYPE);
            aWriter.value(ResourceTypes.ANNOTATION_COLLECTION);
            aWriter.endObject();
        });
    }

    /**
     * Writes the placeholder and accompanying canvases of a range, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    private void writeCanvases(final JsonWriter aWriter, final Range aRange) {
        aRange.getPlaceholderCanvas().ifPresent(canvas -> {
            aWriter.name(JsonKeys.PLACEHOLDER_CANVAS);
            myJsonb.adapter(PlaceholderCanvas.class).toJson(aWriter, canvas);
        });

        aRange.getAccompanyingCanvas().ifPresent(canvas -> {
            aWriter.name(JsonKeys.ACCOMPANYING_CANVAS);
            myJsonb.adapter(AccompanyingCanvas.class).toJson(aWriter, canvas);
        });
    }

    /**
     * Writes the navigation date and place of a range, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aRange The range
     */
    private static void writeNavigation(final JsonWriter aWriter, final Range aRange) {
        aRange.getNavDate().ifPresent(navDate -> {
            aWriter.name(JsonKeys.NAV_DATE);
            aWriter.value(navDate.getString());
        });

        aRange.getNavPlace().ifPresent(navPlace -> {
            aWriter.name(NAV_PLACE);
            NavPlaceAdapter.write(aWriter, navPlace);
        });
    }
}
