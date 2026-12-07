package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.ZonedDateTime;

import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.SupplementaryAnnotations;
import info.freelibrary.iiif.presentation.v3.annotation.Motivation;
import info.freelibrary.iiif.presentation.v3.content.CanvasContent;
import info.freelibrary.iiif.presentation.v3.exts.geo.LineString;
import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlaceFeature;
import info.freelibrary.iiif.presentation.v3.exts.geo.Point;
import info.freelibrary.iiif.presentation.v3.exts.geo.Properties;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.NavDate;
import info.freelibrary.iiif.presentation.v3.properties.Property;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import io.avaje.jsonb.JsonType;

import org.junit.Test;

/**
 * Tests the adapters that let resources usually written inside a parent be serialized on their own.
 */
public class StandaloneAdapterTest {

    /** A test ID. */
    private static final String ID = "https://example.org/iiif/1";

    /**
     * Checks that a collection item serializes on its own, which its {@code toString()} relies on.
     */
    @Test
    public void testCollectionItem() {
        final Collection.Item item = new Collection.Item(new Manifest(ID, new Label("A manifest")));
        final JsonType<Collection.Item> type = IIIFJsonb.standard().type(Collection.Item.class);
        final String json = type.toJson(item);

        assertTrue(json, json.contains("\"type\":\"Manifest\""));
        assertEquals(json, type.toJson(type.fromJson(json)));
        assertEquals(IIIFJsonb.standard().toJsonPretty(item), item.toString());
    }

    /**
     * Checks that canvas content serializes on its own, which its {@code toString()} relies on.
     */
    @Test
    public void testCanvasContent() {
        final CanvasContent content = new CanvasContent(ID);
        final JsonType<CanvasContent> type = IIIFJsonb.standard().type(CanvasContent.class);
        final String json = type.toJson(content);

        assertTrue(json, json.contains("\"type\":\"Canvas\""));
        assertEquals(json, type.toJson(type.fromJson(json)));
        assertEquals(IIIFJsonb.standard().toJsonPretty(content), content.toString());
    }

    /**
     * Checks that a concrete selector class reads and writes through the selector adapter.
     */
    @Test
    public void testConcreteSelector() {
        final MediaFragmentSelector selector = new MediaFragmentSelector(0, 0, 100, 100);
        final JsonType<MediaFragmentSelector> type = IIIFJsonb.standard().type(MediaFragmentSelector.class);
        final String json = type.toJson(selector);
        final MediaFragmentSelector found = type.fromJson(json);

        assertSame(MediaFragmentSelector.class, found.getClass());
        assertEquals(json, type.toJson(found));
    }

    /**
     * Checks that a navigation date is written as the same string a resource's navDate field holds.
     */
    @Test
    public void testNavDate() {
        final NavDate navDate = new NavDate(ZonedDateTime.parse("2010-01-01T00:00:00Z"));
        final String json = roundTrip(NavDate.class, navDate);

        assertEquals("\"" + navDate.getString() + "\"", json);
    }

    /**
     * Checks that a motivation is written as its label.
     */
    @Test
    public void testMotivation() {
        assertEquals("\"painting\"", roundTrip(Motivation.class, new Motivation("painting")));
    }

    /**
     * Checks that supplementary annotations are written as an annotation collection reference.
     */
    @Test
    public void testSupplementaryAnnotations() {
        final String json = roundTrip(SupplementaryAnnotations.class, new SupplementaryAnnotations(ID));

        assertEquals("{\"id\":\"" + ID + "\",\"type\":\"AnnotationCollection\"}", json);
    }

    /**
     * Checks that image service sizes and tiles read and write on their own.
     */
    @Test
    public void testSizeAndTile() {
        assertEquals("{\"height\":200,\"width\":100}", roundTrip(Size.class, new Size(100, 200)));
        assertEquals("{\"height\":512,\"width\":512,\"scaleFactors\":[1,2,4]}",
                roundTrip(Tile.class, new Tile(512, 512, 1, 2, 4)));
    }

    /**
     * Checks that concrete navPlace geometries read and write through the geometry adapter.
     */
    @Test
    public void testGeometries() {
        assertEquals("{\"type\":\"Point\",\"coordinates\":[1.0,2.0]}", roundTrip(Point.class, new Point(1, 2)));
        assertSame(LineString.class, IIIFJsonb.standard().type(LineString.class)
                .fromJson(roundTrip(LineString.class, new LineString(new Point(1, 2), new Point(3, 4)))).getClass());
    }

    /**
     * Checks that navPlace features, their properties and a single property read and write on their own.
     */
    @Test
    public void testNavPlaceFeatureParts() {
        final Property property = new Property("name", "en", "A place");
        final Properties properties = new Properties();

        properties.add(property);

        assertEquals("{\"name\":{\"en\":[\"A place\"]}}", roundTrip(Property.class, property));
        assertEquals("{\"name\":{\"en\":[\"A place\"]}}", roundTrip(Properties.class, properties));
        final NavPlaceFeature feature = new NavPlaceFeature(ID).setProperties(properties).setGeometry(new Point(1, 2));

        assertTrue(roundTrip(NavPlaceFeature.class, feature).contains("\"Feature\""));
    }

    /**
     * Checks that a range item is written as the resource it refers to.
     */
    @Test
    public void testRangeItem() {
        final String json = roundTrip(Range.Item.class, new Range.Item(new Canvas(ID), true));

        assertTrue(json, json.contains("\"type\":\"Canvas\""));
    }

    /**
     * Writes a value, reads it back and checks that writing it again gives the same JSON.
     *
     * @param <T> The type of value
     * @param aClass The value's class
     * @param aValue The value
     * @return The value's JSON
     */
    private static <T> String roundTrip(final Class<T> aClass, final T aValue) {
        final JsonType<T> type = IIIFJsonb.standard().type(aClass);
        final String json = type.toJson(aValue);

        assertEquals(json, type.toJson(type.fromJson(json)));
        return json;
    }
}
