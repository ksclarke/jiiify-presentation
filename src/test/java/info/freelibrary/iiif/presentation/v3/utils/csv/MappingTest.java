package info.freelibrary.iiif.presentation.v3.utils.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * Tests the {@code Mapping} class.
 */
public class MappingTest {

    /** The CSV mapping being tested. */
    private Mapping myMapping;

    /**
     * Sets up the testing environment.
     *
     * @throws Exception If there is trouble setting up the testing environment
     */
    @Before
    public void setUp() throws Exception {
        myMapping = new Mapping();
    }

    /**
     * Tests finding a mapping by key.
     */
    @Test
    public void findByKey() {
        final List<String> aliases = myMapping.findByKey(Keys.PARENT_ID);

        assertNotNull(aliases);
        assertEquals(2, aliases.size());
    }

    /**
     * Tests finding a mapping by key when the supplied key doesn't exist.
     */
    @Test
    public void findByKeyUnknown() {
        final List<String> aliases = myMapping.findByKey(UUID.randomUUID().toString());

        // We should get an empty list
        assertNotNull(aliases);
        assertEquals(0, aliases.size());
    }

    /**
     * Tests finding a mapping by alias.
     */
    @Test
    public void findByAlias() {
        myMapping.findByAlias("Parent ID").ifPresentOrElse(key -> assertEquals(Keys.PARENT_ID, key), Assert::fail);
        myMapping.findByAlias("Parent ARK").ifPresentOrElse(key -> assertEquals(Keys.PARENT_ID, key), Assert::fail);
    }

    /**
     * Tests finding a mapping by an alias that doesn't exist.
     */
    @Test
    public void findByAliasUnknown() {
        myMapping.findByAlias(UUID.randomUUID().toString()).ifPresent(Assert::fail);
    }

    /**
     * Tests checking the presence of a key.
     */
    @Test
    public void checkKeyPresence() {
        assertTrue(myMapping.containsKey(Keys.TITLE));
        assertFalse(myMapping.containsKey(UUID.randomUUID().toString()));
    }

    /**
     * Tests that the path constructor reads a mapping file.
     *
     * @throws IOException If the mapping file can't be read
     */
    @Test
    public void testPathConstructor() throws IOException {
        final Mapping mapping = new Mapping(Path.of("src/main/resources/csv/mapping.yaml"));

        assertEquals(myMapping.getKeys(), mapping.getKeys());
    }

    /**
     * Tests that headers find their row columns through the mapping, without regard to case or separators.
     */
    @Test
    public void testHeadersFindColumns() {
        final RowColumn[] columns = RowColumn.forHeaders(List.of("file_name", "Item ARK", "Format.extent",
                "AltTitle.translated", "IIIF target", "Bucketeer state", "NOTES", "Date.created"));

        assertEquals(RowColumn.FILE_NAME, columns[0]);
        assertEquals(RowColumn.ITEM_ID, columns[1]);
        assertEquals(RowColumn.FORMAT_EXTENT, columns[2]);
        assertEquals(RowColumn.ALT_TITLE_OTHER, columns[3]);
        assertEquals(RowColumn.TARGET, columns[4]);
        assertEquals(RowColumn.BUCKETEER_STATE, columns[5]);
        assertEquals(RowColumn.NOTES, columns[6]);
        assertNull(columns[7]); // A mapping entry that isn't a row column
    }

    /**
     * Tests that a blank value doesn't replace a value an earlier column with the same meaning set.
     */
    @Test
    public void testBlankValueKeepsEarlierValue() {
        final String header = "Summary";
        final String summary = "A summary";
        final RowColumn[] columns = RowColumn.forHeaders(List.of(header, header));

        assertEquals(summary, RowColumn.toRow(columns, List.of(summary, " ")).getSummary().orElse(null));
    }
}
