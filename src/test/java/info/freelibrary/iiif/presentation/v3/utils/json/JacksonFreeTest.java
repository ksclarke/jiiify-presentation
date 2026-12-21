package info.freelibrary.iiif.presentation.v3.utils.json;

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
 * Guards that the project doesn't depend on Jackson again: no source file, in the main, test or benchmark code, may
 * import it.
 */
public class JacksonFreeTest {

    /** The source directories checked. */
    private static final List<Path> SOURCES =
            List.of(Path.of("src/main/java"), Path.of("src/test/java"), Path.of("src/jmh/java"));

    /** An import of Jackson. */
    private static final Pattern JACKSON_IMPORT =
            Pattern.compile("^import\\s+(static\\s+)?com\\.fasterxml\\.jackson\\..*");

    /**
     * Tests that no source file imports Jackson.
     *
     * @throws IOException If the sources cannot be read
     */
    @Test
    public void testNoJacksonImports() throws IOException {
        final List<String> violations = new ArrayList<>();
        int count = 0;

        for (final Path sources : SOURCES) {
            if (!Files.isDirectory(sources)) {
                continue;
            }

            try (Stream<Path> paths = Files.walk(sources)) {
                for (final Path file : paths.filter(path -> path.toString().endsWith(".java")).toList()) {
                    count++;

                    for (final String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                        if (JACKSON_IMPORT.matcher(line.trim()).matches()) {
                            violations.add(file + ": " + line.trim());
                        }
                    }
                }
            }
        }

        assertTrue("No sources were found", count > 100);
        assertEquals(List.of(), violations);
    }
}
