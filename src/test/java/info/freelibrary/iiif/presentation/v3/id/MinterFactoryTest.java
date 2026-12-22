
package info.freelibrary.iiif.presentation.v3.id;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.Before;
import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.properties.Label;

/**
 * Tests of the {@link MinterFactory}.
 */
public class MinterFactoryTest {

    /** The path of a canvas that's added to a manifest; it ends with something that could be a NOID. */
    private static final String ADDED_CANVAS = "/canvas-add1";

    /** A manifest label. */
    private static final Label LABEL = new Label("A label");

    /** The manifest ID. */
    private String myManifestID;

    /**
     * Sets up the testing environment.
     */
    @Before
    public final void setUp() {
        myManifestID = UUID.randomUUID().toString();
    }

    /**
     * Tests the {@link MinterFactory#getMinter(URI)}. This can take up to two seconds to run because the first run
     * initializes the minter.
     */
    @Test
    public final void testGetMinter() {
        assertEquals(DefaultMinter.class.getName(), MinterFactory.getMinter(myManifestID).getClass().getName());
    }

    /**
     * Tests the {@link MinterFactory#getMinter(URI)} when the minter is set via environmental property.
     */
    @Test
    public final void testGetMinterViaEnvProperty() {
        MinterFactory.setMinter(EnvAltMinter.class);
        assertEquals(EnvAltMinter.class.getName(), MinterFactory.getMinter(myManifestID).getClass().getName());
        assertEquals(EnvAltMinter.class.getName(), MinterFactory.clearMinter());
    }

    /**
     * Tests the {@link MinterFactory#getMinter(URI)} when the minter is set via System property.
     */
    @Test
    public final void testGetMinterViaSysProperty() {
        System.setProperty(MinterFactory.MINTER_NAME_PROPERTY, AltMinter.class.getName());
        assertEquals(AltMinter.class.getName(), MinterFactory.getMinter(myManifestID).getClass().getName());
        System.clearProperty(MinterFactory.MINTER_NAME_PROPERTY);
    }

    /**
     * Tests that later calls for a manifest ID return the minter the first call created.
     */
    @Test
    public final void testGetMinterReturnsSameMinter() {
        assertSame(MinterFactory.getMinter(myManifestID), MinterFactory.getMinter(myManifestID));
    }

    /**
     * Tests that a minter created for a manifest is the one returned for the manifest's ID, too.
     */
    @Test
    public final void testGetMinterSameForManifestAndID() {
        final Manifest manifest = newManifest();

        assertSame(MinterFactory.getMinter(manifest), MinterFactory.getMinter(manifest.getID()));
    }

    /**
     * Tests that different manifest IDs get different minters.
     */
    @Test
    public final void testGetMinterDifferentManifests() {
        assertNotSame(MinterFactory.getMinter(myManifestID), MinterFactory.getMinter(UUID.randomUUID().toString()));
    }

    /**
     * Tests that a minter that can't be created isn't remembered, so a later call can still create one.
     */
    @Test
    public final void testGetMinterFailureNotRemembered() {
        System.setProperty(MinterFactory.MINTER_NAME_PROPERTY, "info.freelibrary.NoSuchMinter");

        try {
            assertThrows(MintingException.class, () -> MinterFactory.getMinter(myManifestID));
        } finally {
            System.clearProperty(MinterFactory.MINTER_NAME_PROPERTY);
        }

        assertEquals(DefaultMinter.class, MinterFactory.getMinter(myManifestID).getClass());
    }

    /**
     * Tests that threads asking for the same manifest's minter at the same time all get the same minter.
     *
     * @throws Exception If a thread fails
     */
    @Test
    public final void testGetMinterConcurrently() throws Exception {
        final int threadCount = 8;
        final ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        try {
            final List<Callable<Minter>> calls = IntStream.range(0, threadCount)
                    .mapToObj(index -> (Callable<Minter>) () -> MinterFactory.getMinter(myManifestID)).toList();
            final Set<Minter> minters = executor.invokeAll(calls).stream().map(MinterFactoryTest::get)
                    .collect(Collectors.toSet());

            assertEquals(1, minters.size());
        } finally {
            executor.shutdownNow();
        }
    }

    /**
     * Gets the minter from a completed call.
     *
     * @param aFuture A completed call
     * @return The minter the call returned
     * @throws IllegalStateException If the call failed
     */
    private static Minter get(final Future<Minter> aFuture) {
        try {
            return aFuture.get();
        } catch (final Exception details) {
            throw new IllegalStateException(details);
        }
    }

    /**
     * Tests that a minter that's reused for a manifest learns about IDs added to the manifest after it was created.
     */
    @Test
    public final void testReusedMinterLearnsNewIDs() {
        final Manifest manifest = newManifest();
        final Minter minter = MinterFactory.getMinter(manifest);
        final int remaining = minter.remaining();

        manifest.setCanvases(new Canvas(manifest.getID() + ADDED_CANVAS));

        assertSame(minter, MinterFactory.getMinter(manifest));
        assertEquals(remaining - 1, minter.remaining());
    }

    /**
     * Tests that recording a manifest's IDs more than once doesn't count them more than once.
     */
    @Test
    public final void testAddExistingIDsTwice() {
        final Manifest manifest = newManifest();
        final Minter minter = MinterFactory.getMinter(manifest);

        manifest.setCanvases(new Canvas(manifest.getID() + ADDED_CANVAS));
        minter.addExistingIDs(manifest);

        final int remaining = minter.remaining();

        minter.addExistingIDs(manifest);
        assertEquals(remaining, minter.remaining());
    }

    /**
     * Tests that an ID the minter minted isn't counted again when the minter learns the manifest uses it.
     */
    @Test
    public final void testMintedIDNotCountedTwice() {
        final Manifest manifest = newManifest();
        final Minter minter = MinterFactory.getMinter(manifest);
        final String canvasID = minter.getCanvasID();
        final int remaining = minter.remaining();

        manifest.setCanvases(new Canvas(canvasID));

        assertSame(minter, MinterFactory.getMinter(manifest));
        assertEquals(remaining, minter.remaining());
    }

    /**
     * Tests that a manifest that uses the same canvas ID twice is still rejected.
     */
    @Test
    public final void testDuplicateCanvasID() {
        final Manifest manifest = newManifest();
        final String canvasID = manifest.getID() + "/canvas-twice";

        manifest.setCanvases(new Canvas(canvasID), new Canvas(canvasID));
        assertThrows(MintingException.class, () -> MinterFactory.getMinter(manifest));
    }

    /**
     * Creates a manifest with an ID that no other test uses.
     *
     * @return A new manifest
     */
    private Manifest newManifest() {
        return new Manifest("https://example.org/" + myManifestID, LABEL);
    }
}
