
package info.freelibrary.iiif.presentation.v3.services;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;

import org.junit.Before;
import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.services.ImageService3.Profile;
import info.freelibrary.iiif.presentation.v3.services.image.Feature;
import info.freelibrary.iiif.presentation.v3.services.image.Format;

/**
 * A ImageService3 test.
 */
public class ImageService3Test {

    /** A test profile for level0. */
    private static final Profile LEVEL_0 = Profile.fromLabel("level0").get();

    /** A test profile for level1. */
    private static final Profile LEVEL_1 = Profile.fromLabel("level1").get();

    /** A test profile for level2. */
    private static final Profile LEVEL_2 = Profile.fromLabel("level2").get();

    /** A test image width. */
    private static final int WIDTH = 6000;

    /** A test image height. */
    private static final int HEIGHT = 4000;

    /** A test ID. */
    private String myID;

    /**
     * Sets up the testing environment.
     */
    @Before
    public void setUp() {
        myID = UUID.randomUUID().toString();
    }

    /**
     * Tests getting the image service's ID.
     */
    @Test
    public void testGetID() {
        assertOptEquals(myID, new ImageService3(myID).getID());
    }

    /**
     * Tests getting the image service's profile.
     */
    @Test
    public void testGetProfile() {
        assertOptEquals(LEVEL_0, new ImageService3(myID, Profile.LEVEL_ZERO).getProfile());
        assertOptEquals(LEVEL_1, new ImageService3(myID, Profile.LEVEL_ONE).getProfile());
        assertOptEquals(LEVEL_2, new ImageService3(myID, Profile.LEVEL_TWO).getProfile());
    }

    /**
     * Tests API compliance level one.
     */
    @Test
    public void testLevelOne() {
        assertEquals(LEVEL_1.toString(), Profile.LEVEL_ONE.toString());
        assertEquals(Profile.LEVEL_ONE, Profile.valueOf("LEVEL_ONE"));
    }

    /**
     * Tests API compliance level two.
     */
    @Test
    public void testLevelTwo() {
        assertEquals(LEVEL_2.toString(), Profile.LEVEL_TWO.toString());
        assertEquals(Profile.LEVEL_TWO, Profile.valueOf("LEVEL_TWO"));
    }

    /**
     * Tests API compliance level zero.
     */
    @Test
    public void testLevelZero() {
        assertEquals(LEVEL_0.toString(), Profile.LEVEL_ZERO.toString());
        assertEquals(Profile.LEVEL_ZERO, Profile.valueOf("LEVEL_ZERO"));
    }

    /**
     * Tests creating a profile from a string.
     */
    @Test
    public void testProfileFromString() {
        assertOptEquals(LEVEL_0, Profile.fromLabel(LEVEL_0.toString()));
        assertOptEquals(LEVEL_1, Profile.fromLabel(LEVEL_1.toString()));
        assertOptEquals(LEVEL_2, Profile.fromLabel(LEVEL_2.toString()));
    }

    /**
     * Tests that a new image service has no width or height.
     */
    @Test
    public final void testNoWidthOrHeight() {
        final ImageService3 service = new ImageService3(myID);

        assertTrue(service.getWidth().isEmpty());
        assertTrue(service.getHeight().isEmpty());
    }

    /**
     * Tests that setting a width or height of 0 removes it.
     */
    @Test
    public final void testZeroRemovesWidthAndHeight() {
        final ImageService3 service = new ImageService3(myID).setWidth(WIDTH).setHeight(HEIGHT);

        assertEquals(OptionalInt.of(WIDTH), service.getWidth());
        assertEquals(OptionalInt.of(HEIGHT), service.getHeight());
        assertTrue(service.setWidth(0).setHeight(0).getWidth().isEmpty());
        assertTrue(service.getHeight().isEmpty());
    }

    /**
     * Tests that a negative width is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testNegativeWidth() {
        new ImageService3(myID).setWidth(-1);
    }

    /**
     * Tests that a negative height is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testNegativeHeight() {
        new ImageService3(myID).setHeight(-1);
    }

    /**
     * Tests that setting a largest size of 0 removes it, and that a negative one is rejected.
     */
    @Test
    public final void testMaxSizes() {
        final ImageService3 service = new ImageService3(myID).setMaxWidth(WIDTH).setMaxHeight(HEIGHT).setMaxArea(1L);

        assertEquals(OptionalInt.of(WIDTH), service.getMaxWidth());
        assertTrue(service.setMaxWidth(0).setMaxHeight(0).setMaxArea(0).getMaxWidth().isEmpty());
        assertTrue(service.getMaxHeight().isEmpty());
        assertTrue(service.getMaxArea().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.setMaxArea(-1L));
        assertThrows(IllegalArgumentException.class, () -> service.setMaxWidth(-1));
    }

    /**
     * Tests that a copy's preferred formats and extra features are its own.
     */
    @Test
    public final void testCopyLists() {
        final ImageService3 service = new ImageService3(myID).setPreferredFormats(Format.WEBP)
                .setExtraFeatures(Feature.CORS).setMaxArea(1L);
        final ImageService3 copy = service.copy();

        service.getPreferredFormats().add(Format.PNG);
        service.getExtraFeatures().add(Feature.MIRRORING);

        assertEquals(List.of(Format.WEBP), copy.getPreferredFormats());
        assertEquals(List.of(Feature.CORS), copy.getExtraFeatures());
        assertEquals(OptionalLong.of(1L), copy.getMaxArea());
    }
}
