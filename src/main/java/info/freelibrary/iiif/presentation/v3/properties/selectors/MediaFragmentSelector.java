
package info.freelibrary.iiif.presentation.v3.properties.selectors;

import static info.freelibrary.util.Constants.AMPERSAND;
import static info.freelibrary.util.Constants.COMMA;
import static info.freelibrary.util.Constants.EMPTY;

import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentParser.Fragment;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentParser.Interval;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentParser.Region;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A media fragment selector selects a region of interest in a resource with spatial and/or temporal dimensions
 * (typically a {@link Canvas}). A spatial region is in pixels, or in percent of the resource's width and height (see
 * {@link #isPercent()}); a temporal interval is in seconds.
 */
public class MediaFragmentSelector implements FragmentSelector {

    /** The URI of the <a href="http://www.w3.org/TR/media-frags/">Media Fragments URI specification</a>. */
    public static final URI MEDIA_FRAGMENT_SPECIFICATION_URI = URI.create("http://www.w3.org/TR/media-frags/");

    /** The logger for the MediaFragmentSelector. */
    private static final Logger LOGGER = LoggerFactory.getLogger(MediaFragmentSelector.class, MessageCodes.BUNDLE);

    /** The selector's end, in seconds: positive infinity when the interval has no end. */
    private double myEnd;

    /** Whether the selector's interval was given a start. */
    private boolean myHasStart;

    /** The selector's height. */
    private int myHeight;

    /** Whether the selector's spatial values are percentages. */
    private boolean myIsPercent;

    /** Whether the selector has a spatial part. */
    private boolean myIsSpatial;

    /** Whether the selector has a temporal part. */
    private boolean myIsTemporal;

    /** The selector's start, in seconds. */
    private double myStart;

    /** The selector's width. */
    private int myWidth;

    /** The selector's x-coordinate. */
    private int myX;

    /** The selector's y-coordinate. */
    private int myY;

    /**
     * Creates a media fragment selector from the supplied temporal dimension.
     *
     * @param aEnd The end time of an interval in seconds
     * @throws IllegalArgumentException If the supplied dimension cannot be used to construct a valid media fragment
     */
    public MediaFragmentSelector(final EndTime aEnd) {
        this(null, aEnd);
    }

    /**
     * Creates a media fragment selector from the supplied spatio-temporal dimensions.
     *
     * @param aX A x-coordinate
     * @param aY A y-coordinate
     * @param aWidth A width value
     * @param aHeight a A height value
     * @param aEnd The end time of an interval in seconds
     * @throws IllegalArgumentException If the supplied dimensions cannot be used to construct a valid media fragment
     */
    public MediaFragmentSelector(final EndTime aEnd, final int aX, final int aY, final int aWidth, final int aHeight) {
        this(null, aEnd, aX, aY, aWidth, aHeight);
    }

    /**
     * Creates a media fragment selector from the supplied spatial dimensions, in pixels.
     *
     * @param aX A x-coordinate
     * @param aY A y-coordinate
     * @param aWidth A width value
     * @param aHeight a A height value
     * @throws IllegalArgumentException If any of the supplied dimensions is negative
     */
    public MediaFragmentSelector(final int aX, final int aY, final int aWidth, final int aHeight) {
        setRegion(false, aX, aY, aWidth, aHeight);
    }

    /**
     * Creates a media fragment selector from the supplied temporal dimension.
     *
     * @param aStart The start time of an interval in seconds
     * @throws IllegalArgumentException If the supplied dimension cannot be used to construct a valid media fragment
     */
    public MediaFragmentSelector(final StartTime aStart) {
        this(aStart, null);
    }

    /**
     * Creates a media fragment selector from the supplied temporal dimensions.
     *
     * @param aStart The start time of an interval in seconds
     * @param aEnd The end time of an interval in seconds
     * @throws IllegalArgumentException If the supplied dimensions cannot be used to construct a valid media fragment
     */
    public MediaFragmentSelector(final StartTime aStart, final EndTime aEnd) {
        setInterval(aStart, aEnd);
    }

    /**
     * Creates a media fragment selector from the supplied spatio-temporal dimensions.
     *
     * @param aX A x-coordinate
     * @param aY A y-coordinate
     * @param aWidth A width value
     * @param aHeight a A height value
     * @param aStart The start time of an interval in seconds
     * @param aEnd The end time of an interval in seconds
     * @throws IllegalArgumentException If the supplied dimensions cannot be used to construct a valid media fragment
     */
    public MediaFragmentSelector(final StartTime aStart, final EndTime aEnd, final int aX, final int aY,
            final int aWidth, final int aHeight) {
        setRegion(false, aX, aY, aWidth, aHeight);
        setInterval(aStart, aEnd);
    }

    /**
     * Creates a media fragment selector from the supplied spatio-temporal dimensions.
     *
     * @param aX A x-coordinate
     * @param aY A y-coordinate
     * @param aWidth A width value
     * @param aHeight a A height value
     * @param aStart The start time of an interval in seconds
     * @throws IllegalArgumentException If the supplied dimensions cannot be used to construct a valid media fragment
     */
    public MediaFragmentSelector(final StartTime aStart, final int aX, final int aY, final int aWidth,
            final int aHeight) {
        this(aStart, null, aX, aY, aWidth, aHeight);
    }

    /**
     * Creates a media fragment selector from the supplied string, such as <code>xywh=0,0,100,200</code>,
     * <code>xywh=percent:0,0,50,50</code>, <code>t=10,20</code> or <code>t=10&amp;xywh=0,0,100,200</code>. A leading
     * <code>#</code> is allowed.
     *
     * @param aFragment A media fragment string
     * @throws IllegalArgumentException If the supplied string isn't a valid media fragment
     */
    public MediaFragmentSelector(final String aFragment) {
        final Fragment fragment = MediaFragmentParser.parse(aFragment);

        fragment.region().ifPresent(this::setRegion);
        fragment.interval().ifPresent(this::setInterval);
    }

    /**
     * Creates a media fragment selector from an existing one.
     *
     * @param aSelector The media fragment selector whose values are copied
     */
    public MediaFragmentSelector(final MediaFragmentSelector aSelector) {
        Objects.requireNonNull(aSelector);

        myIsSpatial = aSelector.myIsSpatial;
        myIsPercent = aSelector.myIsPercent;
        myX = aSelector.myX;
        myY = aSelector.myY;
        myWidth = aSelector.myWidth;
        myHeight = aSelector.myHeight;
        myIsTemporal = aSelector.myIsTemporal;
        myHasStart = aSelector.myHasStart;
        myStart = aSelector.myStart;
        myEnd = aSelector.myEnd;
    }

    /**
     * Creates a deep copy of this media fragment selector.
     *
     * @return A deep copy of this media fragment selector
     */
    @Override
    public MediaFragmentSelector copy() {
        return new MediaFragmentSelector(this);
    }

    @Override
    public URI getConformsTo() {
        return MEDIA_FRAGMENT_SPECIFICATION_URI;
    }

    /**
     * Gets the temporal duration for this selector.
     *
     * @return The temporal duration for this selector
     */
    public float getDuration() {
        return (float) (myEnd - myStart);
    }

    /**
     * Gets the temporal end for this selector.
     *
     * @return The temporal end for this selector
     */
    public float getEnd() {
        return (float) myEnd;
    }

    /**
     * Gets the height for this selector.
     *
     * @return The height for this selector
     */
    public int getHeight() {
        return myHeight;
    }

    /**
     * Gets the start for this selector.
     *
     * @return The start for this selector
     */
    public float getStart() {
        return (float) myStart;
    }

    /**
     * Gets the width for this selector.
     *
     * @return The width for this selector
     */
    public int getWidth() {
        return myWidth;
    }

    /**
     * Gets the X coordinate for this selector.
     *
     * @return The X coordinate for this selector
     */
    public int getX() {
        return myX;
    }

    /**
     * Gets the Y coordinate for this selector.
     *
     * @return The Y coordinate for this selector
     */
    public int getY() {
        return myY;
    }

    /**
     * Gets whether this selector has a temporal end.
     *
     * @return True if this selector has a temporal end; else, false
     */
    public boolean hasEnd() {
        return myIsTemporal && myEnd != Double.POSITIVE_INFINITY;
    }

    /**
     * Returns whether this selector's spatial values are percentages of the resource's width and height, rather than
     * pixels. When it's true, {@link #getX()}, {@link #getY()}, {@link #getWidth()} and {@link #getHeight()} return
     * percentages.
     *
     * @return True if this selector is spatial and its values are percentages; else, false
     */
    public boolean isPercent() {
        return myIsSpatial && myIsPercent;
    }

    /**
     * Returns whether this selector is spatial or not.
     *
     * @return True if this selector is spatial; else, false
     */
    public boolean isSpatial() {
        return myIsSpatial;
    }

    /**
     * Returns whether this selector is temporal or not.
     *
     * @return True if this selector is temporal; else, false
     */
    public boolean isTemporal() {
        return myIsTemporal;
    }

    /**
     * Gets the value of the media fragment selector, with the temporal part ordered before the spatial part, as the
     * IIIF Presentation API recommends.
     *
     * @return The serialization of the selector
     */
    @Override
    public String toString() {
        final List<String> list = new ArrayList<>(2);

        if (myIsTemporal) {
            final String start = myHasStart || !hasEnd() ? format(myStart) : EMPTY;
            list.add("t=" + (hasEnd() ? String.join(COMMA, start, format(myEnd)) : start));
        }

        if (myIsSpatial) {
            final String values = String.join(COMMA, Integer.toString(myX), Integer.toString(myY),
                    Integer.toString(myWidth), Integer.toString(myHeight));
            list.add("xywh=" + (myIsPercent ? "percent:" : EMPTY) + values);
        }

        return String.join(AMPERSAND, list);
    }

    /**
     * Sets the spatial part of the selector from a parsed media fragment.
     *
     * @param aRegion A spatial region
     */
    private void setRegion(final Region aRegion) {
        setRegion(aRegion.isPercent(), aRegion.x(), aRegion.y(), aRegion.width(), aRegion.height());
    }

    /**
     * Sets the spatial part of the selector.
     *
     * @param aIsPercent Whether the values are percentages
     * @param aX A x-coordinate
     * @param aY A y-coordinate
     * @param aWidth A width value
     * @param aHeight A height value
     * @throws IllegalArgumentException If any of the values is negative
     */
    private void setRegion(final boolean aIsPercent, final int aX, final int aY, final int aWidth,
            final int aHeight) {
        if (aX < 0 || aY < 0 || aWidth < 0 || aHeight < 0) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_206));
        }

        myIsSpatial = true;
        myIsPercent = aIsPercent;
        myX = aX;
        myY = aY;
        myWidth = aWidth;
        myHeight = aHeight;
    }

    /**
     * Sets the temporal part of the selector from a parsed media fragment.
     *
     * @param aInterval A temporal interval
     */
    private void setInterval(final Interval aInterval) {
        setInterval(aInterval.start(), aInterval.hasStart(), aInterval.end());
    }

    /**
     * Sets the temporal part of the selector from a start and an end, either of which may be null (but not both).
     *
     * @param aStart A start time
     * @param aEnd An end time
     * @throws IllegalArgumentException If the start is negative, or the end precedes the start
     */
    private void setInterval(final StartTime aStart, final EndTime aEnd) {
        if (aStart == null) {
            Objects.requireNonNull(aEnd);
        }

        setInterval(aStart == null ? 0 : aStart.getSeconds(), aStart != null,
                aEnd == null ? Double.POSITIVE_INFINITY : aEnd.getSeconds());
    }

    /**
     * Sets the temporal part of the selector.
     *
     * @param aStart The start, in seconds
     * @param aHasStart Whether the start was given
     * @param aEnd The end, in seconds; positive infinity when there isn't one
     * @throws IllegalArgumentException If the start is negative, or the end precedes the start
     */
    private void setInterval(final double aStart, final boolean aHasStart, final double aEnd) {
        if (!Double.isFinite(aStart) || aStart < 0) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_063));
        }

        if (Double.isNaN(aEnd) || aEnd < aStart) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_062));
        }

        myIsTemporal = true;
        myHasStart = aHasStart;
        myStart = aStart;
        myEnd = aEnd;
    }

    /**
     * Formats a number of seconds without a trailing <code>.0</code> or an exponent.
     *
     * @param aSeconds A number of seconds
     * @return The formatted number
     */
    private static String format(final double aSeconds) {
        return BigDecimal.valueOf(aSeconds).stripTrailingZeros().toPlainString();
    }

    /**
     * A class representing the end time in seconds of an interval used for constructing a
     * {@link MediaFragmentSelector}.
     */
    public static class EndTime {

        /**
         * The end time, in seconds.
         */
        private final double mySeconds;

        /**
         * Creates a new end time.
         *
         * @param aEnd The end time of an interval in seconds
         */
        public EndTime(final Number aEnd) {
            mySeconds = aEnd.doubleValue();
        }

        /**
         * Gets the end time in seconds.
         *
         * @return The end time in seconds
         */
        double getSeconds() {
            return mySeconds;
        }

    }

    /**
     * A class representing the start time in seconds of an interval used for constructing a
     * {@link MediaFragmentSelector}.
     */
    public static class StartTime {

        /**
         * The start time, in seconds.
         */
        private final double mySeconds;

        /**
         * Creates a new start time.
         *
         * @param aStart The start time of an interval in seconds
         */
        public StartTime(final Number aStart) {
            mySeconds = aStart.doubleValue();
        }

        /**
         * Gets the start time in seconds.
         *
         * @return The start time in seconds
         */
        double getSeconds() {
            return mySeconds;
        }

    }

}
