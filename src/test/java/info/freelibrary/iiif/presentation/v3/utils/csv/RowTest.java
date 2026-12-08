package info.freelibrary.iiif.presentation.v3.utils.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import info.freelibrary.json.Json;
import info.freelibrary.util.StringUtils;
import org.junit.Test;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;

/** Tests of the Row class. */
public class RowTest {

    /** A JSON file of rows. */
    private static final Path JSON_FILE = Path.of("src/test/resources/json/jbu-collection.json");

    /**
     * Tests the no-argument constructor.
     */
    @Test
    public void testNoArgConstructor() {
        assertNotNull(new Row());
    }

    /**
     * Tests the row's JSON string form, with its columns in order.
     *
     * @throws IOException If the test fixture can't be read
     */
    @Test
    public void testToString() throws IOException {
        final String json = Json.parse(StringUtils.read(JSON_FILE.toFile())).asArray().get(0).toString();
        final String expected = StringUtils.format("""
            {
              "{}": "Collection",
              "Title": "Japanese Books at UCLA",
              "{}": "ark:/21198/z11g7wqv",
              "Thumbnail": "https://iiif.library.ucla.edu/iiif/2/ark%3A%2F21198%2Fz1pw65h4",
              "Notes": "https://github.com/UCLALibrary/eureka/blob/master/yanai/yanai-collection.csv"
            }""", Keys.OBJECT_TYPE, Keys.ITEM_ID);

        assertEquals(expected, RowColumn.fromJSON(json).toString());
    }

    /**
     * Tests that a row's JSON reads back as the same row.
     */
    @Test
    public void testJsonRoundTrip() {
        final Row row = new Row().setTitle("Another Title").setItemID("ark:/12345/def").setMediaHeight(1080)
                .setMediaWidth(1920);
        final String json = RowColumn.toJSON(row, false);

        assertEquals(json, RowColumn.toJSON(RowColumn.fromJSON(json), false));
        assertEquals(1080, RowColumn.fromJSON(json).getMediaHeight().getAsInt());
    }

    /** Verifies that a freshly deserialized Row has empty Optionals/OptionalInts. */
    @Test
    public void testGettersInitiallyEmpty() {
        final Row row = new Row();

        assertFalse(row.getFileName().isPresent());
        assertFalse(row.getObjectType().isPresent());
        assertFalse(row.getTitle().isPresent());
        assertFalse(row.getItemSequence().isPresent());
        assertFalse(row.getItemID().isPresent());
        assertFalse(row.getParentID().isPresent());
        assertFalse(row.getTarget().isPresent());
        assertFalse(row.getBehavior().isPresent());
        assertFalse(row.getViewingDirection().isPresent());
        assertFalse(row.getBucketeerState().isPresent());
        assertFalse(row.getThumbnail().isPresent());
        assertFalse(row.getMediaHeight().isPresent());
        assertFalse(row.getMediaWidth().isPresent());
        assertFalse(row.getAccessURL().isPresent());
        assertFalse(row.getNotes().isPresent());
    }

    /** Verifies setters populate values and getters return the expected Optionals. */
    @Test
    public void testSettersAndGettersReturnValues() throws MalformedURLException {
        final Row row = new Row();
        final URL url = URI.create("https://example.org/iiif/access").toURL();
        final String fileName = "image/file.jpg";
        final String pageObjType = "Page";
        final String thumbnail = "thumb.jpg";
        final String title = "A Title";
        final String itemSeq = "42";
        final String itemARK = "ark:/12345/abc";
        final String parentARK = "ark:/12345/parent";
        final String target = "Canvas/1";
        final String viewingHint = "paged";
        final String textDirection = "ltr";
        final String bucketeerState = "uploaded";
        final String notes = "Some notes";

        row.setFileName(fileName).setObjectType(pageObjType).setTitle(title).setItemSequence(itemSeq).setItemID(itemARK)
                .setParentID(parentARK).setTarget(target).setBehavior(viewingHint).setViewingDirection(textDirection)
                .setBucketeerState(bucketeerState).setThumbnail(thumbnail).setMediaHeight(1080).setMediaWidth(1920)
                .setAccessURL(url).setNotes(notes);

        assertEquals(fileName, row.getFileName().orElse(null));
        assertEquals(pageObjType, row.getObjectType().orElse(null));
        assertEquals(title, row.getTitle().orElse(null));
        assertEquals(itemSeq, row.getItemSequence().orElse(null));
        assertEquals(itemARK, row.getItemID().orElse(null));
        assertEquals(parentARK, row.getParentID().orElse(null));
        assertEquals(target, row.getTarget().orElse(null));
        assertEquals(viewingHint, row.getBehavior().orElse(null));
        assertEquals(textDirection, row.getViewingDirection().orElse(null));
        assertEquals(bucketeerState, row.getBucketeerState().orElse(null));
        assertEquals(thumbnail, row.getThumbnail().orElse(null));
        assertTrue(row.getMediaHeight().isPresent());
        assertEquals(1080, row.getMediaHeight().getAsInt());
        assertTrue(row.getMediaWidth().isPresent());
        assertEquals(1920, row.getMediaWidth().getAsInt());
        assertTrue(row.getAccessURL().isPresent());
        assertEquals(url, row.getAccessURL().get());
        assertEquals(notes, row.getNotes().orElse(null));
    }

    /** Verifies that blank strings set via setters produce empty Optionals in getters. */
    @Test
    public void testBlankValuesReturnEmptyOptionals() {
        final Row row = new Row();

        row.setTitle("   ").setFileName("\t").setObjectType("").setNotes("  ");

        assertFalse(row.getTitle().isPresent());
        assertFalse(row.getFileName().isPresent());
        assertFalse(row.getObjectType().isPresent());
        assertFalse(row.getNotes().isPresent());
    }

    /** Verifies that setter methods are fluent and return the same instance. */
    @Test
    public void testSetterFluentChaining() {
        final Row row = new Row();
        assertSame(row, row.setTitle("T").setItemID("ID").setParentID("PID").setMediaHeight(1).setMediaWidth(2));
    }

}
