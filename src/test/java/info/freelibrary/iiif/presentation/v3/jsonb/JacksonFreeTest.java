package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Guards that the avaje code doesn't depend on Jackson, directly or through the Jackson-based {@code JSON} utility.
 */
public class JacksonFreeTest {

    /** The source directory of the avaje code. */
    private static final Path SOURCES = Path.of("src/main/java/info/freelibrary/iiif/presentation/v3/jsonb");

    /** Imports of Jackson or of the Jackson-based utility class. */
    private static final Pattern JACKSON_IMPORT = Pattern
            .compile("^import\\s+(static\\s+)?(com\\.fasterxml\\.|info\\.freelibrary\\.iiif\\.presentation\\.v3\\."
                    + "utils\\.(JSON\\b|json\\.(?!JsonParsingException\\b))).*");

    /**
     * Tests that no source file in the avaje package imports Jackson.
     *
     * @throws IOException If the sources cannot be read
     */
    @Test
    public void testNoJacksonImports() throws IOException {
        final List<String> violations = new ArrayList<>();
        final List<Path> files;

        try (Stream<Path> paths = Files.list(SOURCES)) {
            files = paths.filter(path -> path.toString().endsWith(".java")).toList();
        }

        assertTrue("No avaje sources were found", files.size() > 1);

        for (final Path file : files) {
            for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (JACKSON_IMPORT.matcher(line.trim()).matches()) {
                    violations.add(file.getFileName() + ": " + line.trim());
                }
            }
        }

        assertEquals(List.of(), violations);
    }
}
