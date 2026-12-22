
package info.freelibrary.iiif.presentation.v3.properties.selectors;

import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the parts of the <a href="https://www.w3.org/TR/media-frags/">Media Fragments URI</a> syntax that IIIF uses:
 * a spatial dimension (<code>xywh=</code>, in pixels or percent) and a temporal dimension (<code>t=</code>, in normal
 * play time). The <code>track</code> and <code>id</code> dimensions are accepted and ignored; any other dimension is an
 * error.
 */
final class MediaFragmentParser {

    /** The logger for the media fragment parser. */
    private static final Logger LOGGER = LoggerFactory.getLogger(MediaFragmentParser.class, MessageCodes.BUNDLE);

    /** A spatial dimension's value: an optional unit, then x, y, width and height. */
    private static final Pattern SPATIAL = Pattern.compile("(?:(pixel|percent):)?(\\d+),(\\d+),(\\d+),(\\d+)");

    /** A normal play time given in seconds, such as <code>10</code> or <code>10.5</code>. */
    private static final Pattern SECONDS = Pattern.compile("\\d+(?:\\.\\d*)?");

    /** A normal play time given as <code>mm:ss</code> or <code>hh:mm:ss</code>, with optional fractional seconds. */
    private static final Pattern CLOCK = Pattern.compile("(?:(\\d+):)?(\\d{1,2}):(\\d{1,2}(?:\\.\\d*)?)");

    /** The dimensions that select a track or a named part of the media, which a IIIF selector doesn't use. */
    private static final Set<String> IGNORED_DIMENSIONS = Set.of("track", "id");

    /** The prefix of a normal play time, which is the default (and only supported) time format. */
    private static final String NPT_PREFIX = "npt:";

    /** The unit of a spatial dimension that's given in percent. */
    private static final String PERCENT = "percent";

    /** The number of seconds in a minute, and of minutes in an hour. */
    private static final int SIXTY = 60;

    /** The number of seconds in an hour. */
    private static final int SECONDS_PER_HOUR = 3600;

    /**
     * Prevents instantiation of this utility class.
     */
    private MediaFragmentParser() {
        // This is intentionally left empty
    }

    /**
     * Parses a media fragment, with or without a leading <code>#</code>. When a dimension is given more than once, the
     * last one is used, as the Media Fragments specification says.
     *
     * @param aFragment A media fragment
     * @return The fragment's spatial and temporal parts
     * @throws IllegalArgumentException If the fragment isn't valid, or has neither a spatial nor a temporal part
     */
    static Fragment parse(final String aFragment) {
        Optional<Region> region = Optional.empty();
        Optional<Interval> interval = Optional.empty();

        for (final String dimension : getDimensions(aFragment)) {
            final int index = dimension.indexOf('=');
            final String value = dimension.substring(index + 1);

            final String name = dimension.substring(0, index);

            switch (name) {
                case "xywh" -> region = Optional.of(parseRegion(aFragment, value));
                case "t" -> interval = Optional.of(parseInterval(aFragment, value));
                default -> {
                    if (!IGNORED_DIMENSIONS.contains(name)) {
                        throw error(aFragment, MessageCodes.JPA_203, name);
                    }
                }
            }
        }

        if (region.isEmpty() && interval.isEmpty()) {
            throw error(aFragment, MessageCodes.JPA_202);
        }

        return new Fragment(region, interval);
    }

    /**
     * Splits a media fragment into its <code>name=value</code> dimensions, leaving out empty ones.
     *
     * @param aFragment A media fragment, with or without a leading <code>#</code>
     * @return The fragment's dimensions
     * @throws IllegalArgumentException If a dimension has no <code>=</code>
     */
    private static List<String> getDimensions(final String aFragment) {
        final String fragment = Objects.requireNonNull(aFragment).startsWith("#") ? aFragment.substring(1) : aFragment;
        final List<String> dimensions = new ArrayList<>();

        for (final String dimension : fragment.split("&")) {
            if (dimension.indexOf('=') != -1) {
                dimensions.add(dimension);
            } else if (!dimension.isEmpty()) {
                throw error(aFragment, MessageCodes.JPA_203, dimension);
            }
        }

        return dimensions;
    }

    /**
     * Parses the value of a spatial dimension.
     *
     * @param aFragment The whole media fragment, for error messages
     * @param aValue The value of the spatial dimension
     * @return The spatial region
     * @throws IllegalArgumentException If the value isn't a valid spatial dimension
     */
    private static Region parseRegion(final String aFragment, final String aValue) {
        final Matcher matcher = SPATIAL.matcher(aValue);

        if (!matcher.matches()) {
            throw error(aFragment, MessageCodes.JPA_204, aValue);
        }

        try {
            return new Region(PERCENT.equals(matcher.group(1)), Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3)), Integer.parseInt(matcher.group(4)),
                    Integer.parseInt(matcher.group(5)));
        } catch (final NumberFormatException details) {
            throw error(details, aFragment, MessageCodes.JPA_204, aValue);
        }
    }

    /**
     * Parses the value of a temporal dimension: a start, a start and an end, or an end with the start left out.
     *
     * @param aFragment The whole media fragment, for error messages
     * @param aValue The value of the temporal dimension
     * @return The temporal interval
     * @throws IllegalArgumentException If the value isn't a valid temporal dimension
     */
    private static Interval parseInterval(final String aFragment, final String aValue) {
        final String value = aValue.startsWith(NPT_PREFIX) ? aValue.substring(NPT_PREFIX.length()) : aValue;
        final String[] times = value.split(",", -1);

        try {
            return switch (times.length) {
                case 1 -> new Interval(parseTime(times[0]), true, Double.POSITIVE_INFINITY);
                case 2 -> {
                    final boolean hasStart = !times[0].isEmpty();
                    yield new Interval(hasStart ? parseTime(times[0]) : 0, hasStart, parseTime(times[1]));
                }
                default -> throw error(aFragment, MessageCodes.JPA_205, aValue);
            };
        } catch (final NumberFormatException details) {
            throw error(details, aFragment, MessageCodes.JPA_205, aValue);
        }
    }

    /**
     * Parses a normal play time into seconds.
     *
     * @param aTime A time in seconds, or as <code>mm:ss</code> or <code>hh:mm:ss</code>
     * @return The time in seconds
     * @throws NumberFormatException If the time isn't valid
     */
    private static double parseTime(final String aTime) {
        if (SECONDS.matcher(aTime).matches()) {
            return Double.parseDouble(aTime);
        }

        final Matcher matcher = CLOCK.matcher(aTime);

        if (matcher.matches()) {
            final long hours = matcher.group(1) == null ? 0 : Long.parseLong(matcher.group(1));
            final int minutes = Integer.parseInt(matcher.group(2));
            final double seconds = Double.parseDouble(matcher.group(3));

            if (minutes < SIXTY && seconds < SIXTY) {
                return hours * SECONDS_PER_HOUR + minutes * SIXTY + seconds;
            }
        }

        throw new NumberFormatException(aTime);
    }

    /**
     * Creates the exception for a media fragment that can't be parsed.
     *
     * @param aFragment The media fragment
     * @param aMessageCode The code of the message that says what's wrong with it
     * @param aDetails The details that the message uses
     * @return An exception to throw
     */
    private static IllegalArgumentException error(final String aFragment, final String aMessageCode,
            final Object... aDetails) {
        return error(null, aFragment, aMessageCode, aDetails);
    }

    /**
     * Creates the exception for a media fragment that can't be parsed, keeping the exception that caused it.
     *
     * @param aCause The exception that caused the error; may be null
     * @param aFragment The media fragment
     * @param aMessageCode The code of the message that says what's wrong with it
     * @param aDetails The details that the message uses
     * @return An exception to throw
     */
    private static IllegalArgumentException error(final Throwable aCause, final String aFragment,
            final String aMessageCode, final Object... aDetails) {
        final String reason = LOGGER.getMessage(aMessageCode, aDetails);
        return new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_042, aFragment, reason), aCause);
    }

    /**
     * A parsed media fragment.
     *
     * @param region The spatial part, if there is one
     * @param interval The temporal part, if there is one
     */
    record Fragment(Optional<Region> region, Optional<Interval> interval) {
    }

    /**
     * The spatial part of a media fragment.
     *
     * @param isPercent Whether the values are percentages of the media's width and height, rather than pixels
     * @param x The x coordinate
     * @param y The y coordinate
     * @param width The width
     * @param height The height
     */
    record Region(boolean isPercent, int x, int y, int width, int height) {
    }

    /**
     * The temporal part of a media fragment.
     *
     * @param start The start, in seconds; zero when it's left out
     * @param hasStart Whether the start was given
     * @param end The end, in seconds; positive infinity when it's left out
     */
    record Interval(double start, boolean hasStart, double end) {
    }
}
