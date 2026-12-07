package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import io.avaje.jsonb.Jsonb;

import org.junit.Test;

/**
 * Checks that every model class Jackson used to (de)serialize has an avaje adapter. avaje looks adapters up by exact
 * class, so a missing one only shows up when that class is serialized at runtime; this test finds them all at once.
 * The class list is frozen in {@code src/test/resources/avaje-coverage.txt}.
 */
public class AdapterCoverageTest {

    /** The common package prefix of the listed classes. */
    private static final String P = "info.freelibrary.iiif.presentation.v3.";

    /** The list of classes that need adapters. */
    private static final Path CLASS_LIST = Path.of("src/test/resources/avaje-coverage.txt");

    /**
     * Classes that don't need an adapter of their own, with the reason. Everything else in the list has one, including
     * values usually written inside a parent (see {@code NestedValueAdapters}).
     */
    private static final Map<String, String> NESTED_ONLY = Map.of( //
            P + "NavigableResource", "Base class with protected constructors; its subclasses have adapters");

    /**
     * Classes that still need an adapter. Remove a class from this set when it gets one; the test fails if the missing
     * classes don't match {@link #NESTED_ONLY} plus this set exactly, so it can only shrink.
     */
    private static final Set<String> KNOWN_GAPS = Set.of( //
            P + "content.OtherContent"); // Its public API changes from JsonNode to a JSON string in a later step

    /**
     * Tests that each listed class has an adapter in both JSONB configurations, apart from the known gaps.
     *
     * @throws IOException If the class list cannot be read
     * @throws ClassNotFoundException If a listed class no longer exists
     */
    @Test
    public void testAdaptersResolve() throws IOException, ClassNotFoundException {
        final Set<String> missing = new TreeSet<>();

        for (final String name : readClassList()) {
            final Class<?> type = Class.forName(name, false, getClass().getClassLoader());

            if (!resolves(IIIFJsonb.standard(), type) || !resolves(IIIFJsonb.uriLinks(), type)) {
                missing.add(name);
            }
        }

        final Set<String> expected = new TreeSet<>(KNOWN_GAPS);

        expected.addAll(NESTED_ONLY.keySet());
        assertEquals("Classes without avaje adapters (update KNOWN_GAPS if one was fixed)", expected, missing);
    }

    /**
     * Reads the frozen class list, skipping comments and blank lines.
     *
     * @return The listed class names
     * @throws IOException If the list cannot be read
     */
    private static List<String> readClassList() throws IOException {
        return Files.readAllLines(CLASS_LIST, StandardCharsets.UTF_8).stream().map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#")).toList();
    }

    /**
     * Checks whether a JSONB configuration has an adapter for a class.
     *
     * @param aJsonb A JSONB configuration
     * @param aType A class
     * @return True if an adapter is found
     */
    private static boolean resolves(final Jsonb aJsonb, final Class<?> aType) {
        try {
            aJsonb.adapter(aType);
            return true;
        } catch (final RuntimeException details) { // No adapter found, or one that couldn't be built
            return false;
        }
    }
}
