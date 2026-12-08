package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * Keeps the number of source files that depend on Jackson from growing while the project moves to avaje-jsonb. A file
 * counts if it imports Jackson or uses the Jackson-based {@code utils.JSON} class. Lower the limits as each migration
 * step lands; when both reach zero, this test can be replaced by a project-wide {@link JacksonFreeTest}.
 */
public class JacksonRatchetTest {

    /** The most main source files allowed to depend on Jackson. */
    private static final int MAIN_LIMIT = 137;

    /** The most test source files allowed to depend on Jackson. */
    private static final int TEST_LIMIT = 26;

    /** A Jackson import, an import of the Jackson-based utility, or a use of it (including from its own package). */
    private static final Pattern JACKSON_USE = Pattern.compile("^import\\s+(static\\s+)?com\\.fasterxml\\.|"
            + "^import\\s+info\\.freelibrary\\.iiif\\.presentation\\.v3\\.utils\\.JSON;|\\bJSON\\.[A-Za-z_]",
            Pattern.MULTILINE);

    /**
     * Tests that the main sources haven't gained any Jackson dependencies.
     *
     * @throws IOException If the sources cannot be read
     */
    @Test
    public void testMainSources() throws IOException {
        check(Path.of("src/main/java"), MAIN_LIMIT);
    }

    /**
     * Tests that the test sources haven't gained any Jackson dependencies.
     *
     * @throws IOException If the sources cannot be read
     */
    @Test
    public void testTestSources() throws IOException {
        check(Path.of("src/test/java"), TEST_LIMIT);
    }

    /**
     * Checks that no more than the allowed number of files in a source tree depend on Jackson.
     *
     * @param aRoot A source tree
     * @param aLimit The most files allowed to depend on Jackson
     * @throws IOException If the sources cannot be read
     */
    private static void check(final Path aRoot, final int aLimit) throws IOException {
        final List<Path> files;

        try (Stream<Path> paths = Files.walk(aRoot)) {
            files = paths.filter(path -> path.toString().endsWith(".java")).filter(JacksonRatchetTest::usesJackson)
                    .toList();
        }

        assertTrue(aRoot + " has " + files.size() + " files that depend on Jackson; the limit is " + aLimit +
                ". Use avaje-jsonb (IIIFJsonb) instead.", files.size() <= aLimit);
    }

    /**
     * Checks whether a source file depends on Jackson.
     *
     * @param aFile A Java source file
     * @return True if the file imports Jackson or uses the Jackson-based utility class
     */
    private static boolean usesJackson(final Path aFile) {
        try {
            return JACKSON_USE.matcher(Files.readString(aFile, StandardCharsets.UTF_8)).find();
        } catch (final IOException details) {
            throw new UncheckedIOException(details);
        }
    }
}
