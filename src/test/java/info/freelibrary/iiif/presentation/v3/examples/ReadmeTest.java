
package info.freelibrary.iiif.presentation.v3.examples;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.id.MinterFactory;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.utils.Manifestor;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;

/**
 * Examples from documentation.
 */
public class ReadmeTest {

    /** The extension of the JSON files the examples write. */
    private static final String JSON_EXT = ".json";

    /** The language of the labels in the example. */
    private static final String ENGLISH = "en";

    /**
     * The example of reading and changing a manifest from the README.md.
     *
     * @throws IOException If there is trouble reading or writing a file.
     */
    @Test
    public final void testReadmeExample() throws IOException {
        final Manifestor manifestor = new Manifestor();
        final Manifest manifest = manifestor.readManifest(new File(TestUtils.TEST_DIR, "z1960050.json"));
        final File outputFile = File.createTempFile("z1960050", JSON_EXT);

        manifest.getMetadata().add(new Metadata("Contributor", "Your Name Here"));
        manifestor.write(manifest, outputFile);

        assertTrue(outputFile.exists());
        outputFile.deleteOnExit();
    }

    /**
     * The example of creating a manifest from the README.md.
     *
     * @throws IOException If there is trouble writing a file.
     */
    @Test
    public final void testReadmeCreateExample() throws IOException {
        final File outputFile = File.createTempFile("manifest", JSON_EXT);
        final Manifestor manifestor = new Manifestor();

        // The README's example, except that it writes to a temporary file and keeps repeated strings in constants
        final var manifest = new Manifest("https://example.org/iiif/book1/manifest", new Label(ENGLISH, "Book 1"));
        final var canvas = new Canvas(MinterFactory.getMinter(manifest), new Label(ENGLISH, "Page 1"));
        final var image = new ImageContent("https://example.org/images/page1.jpg").setWidthHeight(1200, 1800);

        manifest.setCanvases(canvas.setWidthHeight(1200, 1800).paintWith(image));
        manifestor.write(manifest, outputFile);

        outputFile.deleteOnExit();
        assertEquals(1, manifestor.readManifest(outputFile).getCanvases().size());
    }
}
