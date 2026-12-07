package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

    /** The list of classes that need adapters. */
    private static final Path CLASS_LIST = Path.of("src/test/resources/avaje-coverage.txt");

    /**
     * Classes known to have no adapter yet. Remove a class from this set when it gets one; the test fails if the set
     * doesn't match what's missing, so it can only shrink.
     */
    private static final Set<String> KNOWN_GAPS = Set.of( //
            "info.freelibrary.iiif.presentation.v3.Collection$Item", //
            "info.freelibrary.iiif.presentation.v3.NavigableResource", //
            "info.freelibrary.iiif.presentation.v3.Range$Item", //
            "info.freelibrary.iiif.presentation.v3.SupplementaryAnnotations", //
            "info.freelibrary.iiif.presentation.v3.annotation.Motivation", //
            "info.freelibrary.iiif.presentation.v3.content.CanvasContent", //
            "info.freelibrary.iiif.presentation.v3.content.OtherContent", //
            "info.freelibrary.iiif.presentation.v3.exts.geo.LineString", //
            "info.freelibrary.iiif.presentation.v3.exts.geo.MultiLineString", //
            "info.freelibrary.iiif.presentation.v3.exts.geo.MultiPoint", //
            "info.freelibrary.iiif.presentation.v3.exts.geo.NavPlaceFeature", //
            "info.freelibrary.iiif.presentation.v3.exts.geo.Point", //
            "info.freelibrary.iiif.presentation.v3.exts.geo.Properties", //
            "info.freelibrary.iiif.presentation.v3.properties.NavDate", //
            "info.freelibrary.iiif.presentation.v3.properties.Property", //
            "info.freelibrary.iiif.presentation.v3.properties.selectors.ImageApiSelector", //
            "info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector", //
            "info.freelibrary.iiif.presentation.v3.properties.selectors.PointSelector", //
            "info.freelibrary.iiif.presentation.v3.properties.selectors.SvgSelector", //
            "info.freelibrary.iiif.presentation.v3.services.image.Size", //
            "info.freelibrary.iiif.presentation.v3.services.image.Tile");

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

        assertEquals("Classes without avaje adapters (update KNOWN_GAPS if one was fixed)", new TreeSet<>(KNOWN_GAPS),
                missing);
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
        } catch (final RuntimeException details) { // avaje's "No JsonAdapter" failure, or an adapter that can't be built
            return false;
        }
    }
}
