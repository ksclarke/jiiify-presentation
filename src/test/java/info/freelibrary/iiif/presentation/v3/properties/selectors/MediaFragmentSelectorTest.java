
package info.freelibrary.iiif.presentation.v3.properties.selectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.util.Constants;
import info.freelibrary.util.StringUtils;

import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector.EndTime;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector.StartTime;

/**
 * Tests of the media fragment selector.
 */
public class MediaFragmentSelectorTest {

    /** A sample height value. */
    private static final int HEIGHT = 300;

    /** A sample width value. */
    private static final int WIDTH = 750;

    /** A sample X value. */
    private static final int X = 0;

    /** A sample XYWH template. */
    private static final String XYWH_FRAGMENT = StringUtils.format("xywh={},{},{},{}", 0, 1, WIDTH, HEIGHT);

    /** A sample Y value. */
    private static final int Y = 1;

    /** A spatial fragment given in percent. */
    private static final String PERCENT_FRAGMENT = "xywh=percent:10,20,30,40";

    /** A temporal fragment and a spatial fragment given in percent. */
    private static final String TIMED_PERCENT_FRAGMENT = "t=5&" + PERCENT_FRAGMENT;

    /** A spatial fragment that isn't valid. */
    private static final String BAD_SPATIAL_FRAGMENT = "xywh=bad";

    /** A temporal fragment whose end precedes its start. */
    private static final String END_BEFORE_START_FRAGMENT = "t=20,10";

    /** A temporal fragment with its start left out. */
    private static final String NO_START_FRAGMENT = "t=,20";

    /** A temporal fragment with a start and an end. */
    private static final String START_END_FRAGMENT = "t=10,20";

    /**
     * Test the <code>conformsTo()</code> method.
     */
    @Test
    public final void testConformsTo() {
        assertEquals(MediaFragmentSelector.MEDIA_FRAGMENT_SPECIFICATION_URI,
                new MediaFragmentSelector(XYWH_FRAGMENT).getConformsTo());
    }

    /**
     * Tests constructing a media fragment selector with a start time that doesn't precede the end time.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorEndBeforeStartT() {
        new MediaFragmentSelector(new StartTime(10), new EndTime(1));
    }

    /**
     * Tests constructing a media fragment selector with a negative start time.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorNegativeStartEndT() {
        new MediaFragmentSelector(new StartTime(-1), new EndTime(10));
    }

    /**
     * Tests constructing a media fragment selector with numeric spatial dimensions.
     */
    @Test
    public final void testConstructorNumericXYWH() {
        assertEquals(XYWH_FRAGMENT, new MediaFragmentSelector(X, Y, WIDTH, HEIGHT).toString());
    }

    /**
     * Tests constructing a media fragment selector with StartTime and EndTime temporal dimensions and numeric spatial
     * dimensions.
     */
    @Test
    public final void testConstructorStartEndNumericTXYWH() {
        assertEquals("t=15,45&xywh=0,1,750,300",
                new MediaFragmentSelector(new StartTime(15), new EndTime(45), X, Y, WIDTH, HEIGHT).toString());
        assertEquals("t=2.5&xywh=0,1,750,300",
                new MediaFragmentSelector(new StartTime(2.5), X, Y, WIDTH, HEIGHT).toString());
        assertEquals("t=,45&xywh=0,1,750,300",
                new MediaFragmentSelector(new EndTime(45), X, Y, WIDTH, HEIGHT).toString());
    }

    /**
     * Tests constructing a media fragment selector with StartTime and EndTime temporal dimensions.
     */
    @Test
    public final void testConstructorStartEndT() {
        assertEquals("t=15,45", new MediaFragmentSelector(new StartTime(15), new EndTime(45)).toString());
        assertEquals("t=2.5", new MediaFragmentSelector(new StartTime(2.5f)).toString());
        assertEquals("t=,45", new MediaFragmentSelector(new EndTime(45)).toString());
    }

    /**
     * Tests constructing a media fragment selector with no time.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorStringEmptyTime() {
        new MediaFragmentSelector("t=,");
    }

    /**
     * Tests constructing a media fragment selector with a temporal fragment.
     */
    @Test
    public final void testConstructorStringT() {
        final String[] fragments = { "t=30,60", "t=30", "t=,60" };

        for (final String fragment : fragments) {
            assertEquals(fragment, new MediaFragmentSelector(fragment).toString());
        }
    }

    /**
     * Tests constructing a media fragment selector with a spatio-temporal fragment.
     */
    @Test
    public final void testConstructorStringTXYWH() {
        final String[] fragments = { "t=30,60&xywh=0,1,750,300", "t=30&xywh=0,1,750,300", "t=,60&xywh=0,1,750,300" };

        for (final String fragment : fragments) {
            assertEquals(fragment, new MediaFragmentSelector(fragment).toString());
        }
    }

    /**
     * Tests constructing a media fragment selector with a spatial fragment.
     */
    @Test
    public final void testConstructorStringXYWH() {
        assertEquals(XYWH_FRAGMENT, new MediaFragmentSelector(XYWH_FRAGMENT).toString());
    }

    /**
     * Tests that the optional pixel unit is accepted and left out of the serialization.
     */
    @Test
    public final void testConstructorStringPixelUnit() {
        final MediaFragmentSelector selector = new MediaFragmentSelector("xywh=pixel:0,1,750,300");

        assertEquals(XYWH_FRAGMENT, selector.toString());
        assertFalse(selector.isPercent());
    }

    /**
     * Tests a spatial fragment given in percent.
     */
    @Test
    public final void testConstructorStringPercent() {
        final MediaFragmentSelector selector = new MediaFragmentSelector(PERCENT_FRAGMENT);

        assertEquals(PERCENT_FRAGMENT, selector.toString());
        assertTrue(selector.isPercent());
        assertEquals(10, selector.getX());
        assertEquals(20, selector.getY());
        assertEquals(30, selector.getWidth());
        assertEquals(40, selector.getHeight());
    }

    /**
     * Tests that a copy keeps the percent unit.
     */
    @Test
    public final void testCopyKeepsPercent() {
        final MediaFragmentSelector copy = new MediaFragmentSelector(TIMED_PERCENT_FRAGMENT).copy();

        assertEquals(TIMED_PERCENT_FRAGMENT, copy.toString());
        assertTrue(copy.isPercent());
    }

    /**
     * Tests that selectors without a percent region aren't percent.
     */
    @Test
    public final void testIsPercentWithoutPercent() {
        assertFalse(new MediaFragmentSelector(X, Y, WIDTH, HEIGHT).isPercent());
        assertFalse(new MediaFragmentSelector(START_END_FRAGMENT).isPercent());
    }

    /**
     * Tests that a leading hash is allowed.
     */
    @Test
    public final void testConstructorStringHash() {
        assertEquals(XYWH_FRAGMENT, new MediaFragmentSelector(Constants.HASH + XYWH_FRAGMENT).toString());
    }

    /**
     * Tests the supported normal play time formats.
     */
    @Test
    public final void testConstructorStringTimeFormats() {
        assertEquals(START_END_FRAGMENT, new MediaFragmentSelector("t=npt:10,20").toString());
        assertRoundTrip("t=10.5,20.25");
        assertEquals("t=70,3720.5", new MediaFragmentSelector("t=00:01:10,1:02:00.5").toString());
        assertEquals("t=70", new MediaFragmentSelector("t=1:10").toString());
        assertRoundTrip("t=0,20");
    }

    /**
     * Tests that the temporal part is serialized before the spatial part.
     */
    @Test
    public final void testConstructorStringDimensionOrder() {
        assertEquals("t=10,20&xywh=0,1,750,300", new MediaFragmentSelector(XYWH_FRAGMENT + "&t=10,20").toString());
    }

    /**
     * Tests that the last of a repeated dimension is used.
     */
    @Test
    public final void testConstructorStringLastDimensionWins() {
        assertEquals("t=2", new MediaFragmentSelector("t=1&t=2").toString());
    }

    /**
     * Tests that the track and id dimensions are ignored.
     */
    @Test
    public final void testConstructorStringIgnoredDimensions() {
        assertEquals(START_END_FRAGMENT, new MediaFragmentSelector("t=10,20&track=audio&id=chapter1").toString());
    }

    /**
     * Tests that invalid fragments are rejected.
     */
    @Test
    public final void testConstructorStringInvalid() {
        final String[] fragments = { "", "#", "track=audio", "id=chapter1", "foo=bar", "t=10&foo=bar", "xywh",
            BAD_SPATIAL_FRAGMENT, "xywh=1.5,2,3,4", "xywh=-1,2,3,4", "xywh=1,2,3", "xywh=em:1,2,3,4",
            "xywh=99999999999,1,1,1", "t=bad", "t=", "t=10,", "t=1,2,3", "t=00:60", "t=1:00:60", "t=smpte:00:01:10:05",
            "t=clock:2011-10-01T23:00:45Z", END_BEFORE_START_FRAGMENT };

        for (final String fragment : fragments) {
            assertThrows(fragment, IllegalArgumentException.class, () -> new MediaFragmentSelector(fragment));
        }
    }

    /**
     * Tests the message for a fragment that can't be parsed.
     */
    @Test
    public final void testConstructorStringInvalidMessage() {
        final IllegalArgumentException details =
                assertThrows(IllegalArgumentException.class, () -> new MediaFragmentSelector(BAD_SPATIAL_FRAGMENT));

        assertEquals("Error while parsing media fragment 'xywh=bad': 'bad' isn't a valid spatial dimension",
                details.getMessage());
    }

    /**
     * Tests that a fragment whose end precedes its start is rejected with the constructors' message.
     */
    @Test
    public final void testConstructorStringEndBeforeStartMessage() {
        final IllegalArgumentException details = assertThrows(IllegalArgumentException.class,
                () -> new MediaFragmentSelector(END_BEFORE_START_FRAGMENT));

        assertTrue(details.getMessage(), details.getMessage().contains("start time must precede end time"));
    }

    /**
     * Tests whether selectors have a temporal end, including selectors that aren't temporal.
     */
    @Test
    public final void testHasEnd() {
        assertFalse(new MediaFragmentSelector(XYWH_FRAGMENT).hasEnd());
        assertFalse(new MediaFragmentSelector("t=10").hasEnd());
        assertTrue(new MediaFragmentSelector(START_END_FRAGMENT).hasEnd());
        assertTrue(new MediaFragmentSelector(NO_START_FRAGMENT).hasEnd());
    }

    /**
     * Tests that a copy keeps a left-out start.
     */
    @Test
    public final void testCopyKeepsMissingStart() {
        assertEquals(NO_START_FRAGMENT, new MediaFragmentSelector(NO_START_FRAGMENT).copy().toString());
    }

    /**
     * Tests that a small fraction of a second is serialized without an exponent.
     */
    @Test
    public final void testConstructorSmallFraction() {
        assertEquals("t=0.0001", new MediaFragmentSelector(new StartTime(0.0001)).toString());
    }

    /**
     * Tests that a negative spatial value is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorNegativeXYWH() {
        new MediaFragmentSelector(-1, Y, WIDTH, HEIGHT);
    }

    /**
     * Tests that a negative end without a start is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorNegativeEndT() {
        new MediaFragmentSelector(new EndTime(-5));
    }

    /**
     * Tests that an infinite start is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorInfiniteStartT() {
        new MediaFragmentSelector(new StartTime(Double.POSITIVE_INFINITY));
    }

    /**
     * Tests that an end that isn't a number is rejected.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testConstructorNotANumberEndT() {
        new MediaFragmentSelector(new StartTime(1), new EndTime(Double.NaN));
    }

    /**
     * Checks that a fragment is serialized just as it was given.
     *
     * @param aFragment A media fragment
     */
    private static void assertRoundTrip(final String aFragment) {
        assertEquals(aFragment, new MediaFragmentSelector(aFragment).toString());
    }
}
