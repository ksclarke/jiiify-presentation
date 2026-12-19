
package info.freelibrary.iiif.presentation.v3.utils.csv;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.replaceIDs;
import static info.freelibrary.util.Constants.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;
import info.freelibrary.util.FileUtils;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.RegexFileFilter;
import info.freelibrary.util.ThrowingConsumer;
import info.freelibrary.util.ThrowingFunction;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/** Tests the Mapper class. */
public class MapperTest {

    /** A test logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(MapperTest.class, MessageCodes.BUNDLE);

    /** A collection document name used in testing. */
    private static final String COLLECTION_DOC = "ark%3A%2F21198%2Fz11g7wqv.json";

    /** A manifest for testing a more complex manifest. */
    private static final String MANIFEST = "ark%3A%2F21198%2Fz1wq7d7z.json";

    /** A manifest for testing a simple manifest. */
    private static final String SIMPLE_MANIFEST = "ark%3A%2F21198%2Fz1650fs5.json";

    /** A collection fixture for testing. */
    private static final Path COLLECTION_FIXTURE = Path.of("src/test/resources/json/jbu-single/collection.json");

    /** A manifest fixture for testing. */
    private static final Path MANIFEST_FIXTURE = Path.of("src/test/resources/json/jbu-single/manifest.json");

    /** A manifest fixture for testing. */
    private static final Path SIMPLE_MANIFEST_FIXTURE = Path.of("src/test/resources/json/arce/" + SIMPLE_MANIFEST);

    /** A CSV file for testing. */
    private static final Path CSV_FILE = Path.of("src/test/resources/csv/jbu-collection.csv");

    /** A directory containing JSON files corresponding to multipart CSV files. */
    private static final String EXPECTED_RESULTS = "src/test/resources/json/multi-part";

    /** The server to test with. */
    private static final URI SERVER = URI.create("https://iiif.library.ucla.edu");

    /** The IIIF image server to test with. */
    private static final URI IIIF_SERVER = URI.create("https://iiif.library.ucla.edu/iiif/2");

    /** The test's name. */
    @Rule
    public TestName myTestName = new TestName();

    /** The ZIP file path to use in testing. */
    private Path myZipFile;

    /** Sets up the testing environment. */
    @Before
    public void setUp() {
        myZipFile = Path.of("target", UUID.randomUUID() + "-output.zip");
    }

    /**
     * Tests mapping the multipart examples.
     *
     * @throws Exception If there is an exception while running the test
     */
    @Test
    @SuppressWarnings({ "JvmTaintAnalysis" }) // Suppresses Qodana taint warnings (we control the input here)
    public void testMultiPartMapping() throws Exception {
        try (Stream<Path> fileStream = Files.list(TestUtils.MULTIPART_CSV_DIR)
                .filter(TestUtils::isSmallMultipartCsv)) {
            assertEquals(0, new Mapper(fileStream, myZipFile).map(SERVER, IIIF_SERVER));
            assertTrue(Files.exists(myZipFile));

            // Check that the ZIP file contains the expected JSON files
            try (ZipFile zipFile = new ZipFile(myZipFile.toFile())) {
                zipFile.stream().filter(entry -> !entry.isDirectory()).forEach(ThrowingConsumer.uncheck(entry -> {
                    try (InputStream inStream = zipFile.getInputStream(entry)) {
                        final String found = new String(inStream.readAllBytes(), StandardCharsets.UTF_8);
                        final String expected = Files.readString(Path.of(EXPECTED_RESULTS, entry.getName()));
                        final String entryName = entry.getName();

                        // We can't test this issue/collection because we're not loading its large CSVs
                        if (!"ark%3A%2F21198%2Fz1bc6271.json".equals(entryName)) {
                            TestUtils.assertEquals(myTestName, replaceIDs(expected), replaceIDs(found));
                        }
                    }
                }));
            }
        }
    }

    /**
     * Tests mapping a ZIP file with simple and complex works.
     */
    @Test
    public void testMapperMixedZip() throws Exception {
        final Path source = Path.of("src/test/resources/zip/arce-hcc.zip");
        final int result = new Mapper(Stream.of(source), myZipFile).map(SERVER, IIIF_SERVER);

        assertEquals(0, result);
        assertTrue(Files.exists(myZipFile));

        try (FileSystem fileSystem = FileSystems.newFileSystem(myZipFile, (ClassLoader) null)) {
            final Path root = fileSystem.getPath(SLASH);
            final Optional<String> content;

            try (Stream<Path> paths = Files.list(root)) {
                content = paths.filter(path -> SIMPLE_MANIFEST.equals(path.getFileName().toString()))
                        .map(ThrowingFunction.uncheck(Files::readString)).findFirst();

                content.ifPresentOrElse(ThrowingConsumer.uncheck((String manifest) -> {
                    final String expected = replaceIDs(Files.readString(SIMPLE_MANIFEST_FIXTURE));
                    final String found = replaceIDs(manifest);

                    TestUtils.assertEquals(myTestName, expected, found);
                }), () -> fail(LOGGER.getMessage(MessageCodes.JPA_196)));
            }
        }

        Files.delete(myZipFile);
    }

    /**
     * Tests that the database is kept in a directory only its owner can open, and that the directory is deleted when
     * the Mapper is closed.
     *
     * @throws Exception If there is trouble creating or closing the Mapper
     */
    @Test
    public void testMapperDatabaseIsPrivate() throws Exception {
        final Mapper mapper = new Mapper(Stream.of(CSV_FILE), myZipFile);
        final Path dbFile = mapper.getDatabaseFile();
        final Path dbDir = dbFile.getParent();

        try {
            assertTrue(Files.exists(dbFile));
            assumeTrue(dbDir.getFileSystem().supportedFileAttributeViews().contains("posix"));
            assertEquals(PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(dbDir));
        } finally {
            mapper.close();
        }

        assertFalse(Files.exists(dbDir));
        Files.deleteIfExists(myZipFile);
    }

    /** Tests that no exception is thrown when the Mapper is initialized. */
    @Test
    public void testMapperInit() throws Exception {
        final int result = new Mapper(Stream.of(CSV_FILE), myZipFile).map(SERVER, IIIF_SERVER);

        assertEquals(0, result);
        testZipFiles(myZipFile);
        assertTrue(Files.exists(myZipFile));
        Files.delete(myZipFile);
    }

    /**
     * Tests the functionality of the Mapper class when initializing with multiple input files. This method verifies the
     * Mapper processes all specified files correctly, generates the expected outputs, and writes them into a ZIP file.
     *
     * @throws Exception if any error occurs during file processing, Mapper execution, or file system operations.
     */
    @Test
    public void testMapperInitFiles() throws Exception {
        final File dir = new File("src/test/resources/csv");
        final File[] files = FileUtils.listFiles(dir, new RegexFileFilter(".*-2-.*"));
        final int result = new Mapper(Arrays.stream(files).map(File::toPath), myZipFile).map(SERVER, IIIF_SERVER);

        assertEquals(0, result);
        testZipFiles(myZipFile);
        assertTrue(Files.exists(myZipFile));
        Files.delete(myZipFile);
    }

    /**
     * Validates the contents of the specified ZIP file by comparing its data against predefined fixtures.
     *
     * @param aZipFile the path to the ZIP file to be tested
     * @throws IOException if an I/O error occurs while accessing the file system or reading files within the ZIP
     */
    private void testZipFiles(final Path aZipFile) throws IOException {
        try (FileSystem fileSystem = FileSystems.newFileSystem(aZipFile, (ClassLoader) null)) {
            final String expectedCollection = Files.readString(COLLECTION_FIXTURE);
            final String foundCollection = Files.readString(fileSystem.getPath(COLLECTION_DOC));
            final String expectedManifest = Files.readString(MANIFEST_FIXTURE);
            final String foundManifest = Files.readString(fileSystem.getPath(MANIFEST));

            // TestUtils normalizes the JSON to make it easier to compare
            TestUtils.assertEquals(myTestName, replaceIDs(expectedCollection), replaceIDs(foundCollection));
            TestUtils.assertEquals(myTestName, replaceIDs(expectedManifest), replaceIDs(foundManifest));
        }
    }
}
