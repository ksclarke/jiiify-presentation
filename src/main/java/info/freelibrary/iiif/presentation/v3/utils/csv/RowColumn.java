
package info.freelibrary.iiif.presentation.v3.utils.csv;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.regex.Pattern;

import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * The columns of a CSV {@link Row}: each column's name, and how its value is read from and written to text. The
 * columns are listed in the order a row writes them as JSON.
 */
enum RowColumn {

    /** The image file path. */
    FILE_NAME(Keys.FILE_NAME, Row::getFileName, Row::setFileName),

    /** The object type. */
    OBJECT_TYPE(Keys.OBJECT_TYPE, Row::getObjectType, Row::setObjectType),

    /** The IIIF resource type. */
    RESOURCE_TYPE(Keys.RESOURCE_TYPE, Row::getResourceType, Row::setResourceType),

    /** The title. */
    TITLE(Keys.TITLE, Row::getTitle, Row::setTitle),

    /** The position among the parent's children. */
    ITEM_SEQUENCE(Keys.ITEM_SEQUENCE, Row::getItemSequence, Row::setItemSequence),

    /** The item ID. */
    ITEM_ID(Keys.ITEM_ID, Row::getItemID, Row::setItemID),

    /** The parent's ID. */
    PARENT_ID(Keys.PARENT_ID, Row::getParentID, Row::setParentID),

    /** The IIIF target. */
    TARGET(Keys.TARGET, Row::getTarget, Row::setTarget),

    /** The IIIF behavior. */
    BEHAVIOR(Keys.BEHAVIOR, Row::getBehavior, Row::setBehavior),

    /** The viewing direction. */
    VIEWING_DIRECTION(Keys.VIEWING_DIRECTION, Row::getViewingDirection, Row::setViewingDirection),

    /** The Bucketeer state. */
    BUCKETEER_STATE(Keys.BUCKETEER_STATE, Row::getBucketeerState, Row::setBucketeerState),

    /** The thumbnail. */
    THUMBNAIL(Keys.THUMBNAIL, Row::getThumbnail, Row::setThumbnail),

    /** The media height, in pixels. */
    MEDIA_HEIGHT(Keys.MEDIA_HEIGHT, row -> text(row.getMediaHeight()), (row, value) -> row.setMediaHeight(
            integer(Keys.MEDIA_HEIGHT, value)), true),

    /** The media width, in pixels. */
    MEDIA_WIDTH(Keys.MEDIA_WIDTH, row -> text(row.getMediaWidth()), (row, value) -> row.setMediaWidth(
            integer(Keys.MEDIA_WIDTH, value)), true),

    /** The IIIF access URL. */
    ACCESS_URL(Keys.ACCESS_URL, row -> row.getAccessURL().map(URL::toString), (row, value) -> row.setAccessURL(
            url(Keys.ACCESS_URL, value))),

    /** The processing notes. */
    NOTES(Keys.NOTES, Row::getNotes, Row::setNotes),

    /** The representative image. */
    REPRESENTATIVE_IMAGE(Keys.REPRESENTATIVE_IMAGE, Row::getRepresentativeImage, Row::setRepresentativeImage),

    /** The collection masthead. */
    MASTHEAD(Keys.MASTHEAD, Row::getMasthead, Row::setMasthead),

    /** The descriptive note. */
    DESCRIPTIVE_NOTE(Keys.DESCRIPTIVE_NOTE, Row::getDescriptiveNote, Row::setDescriptiveNote),

    /** The contents note. */
    CONTENTS_NOTE(Keys.CONTENTS_NOTE, Row::getContentsNote, Row::setContentsNote),

    /** The alternate title. */
    ALT_TITLE_OTHER(Keys.ALT_TITLE_OTHER, Row::getAltTitleOther, Row::setAltTitleOther),

    /** The visibility. */
    VISIBILITY(Keys.VISIBILITY, Row::getVisibility, Row::setVisibility),

    /** The copyright status. */
    COPYRIGHT_STATUS(Keys.COPYRIGHT_STATUS, Row::getCopyrightStatus, Row::setCopyrightStatus),

    /** The copyright holder. */
    COPYRIGHT_HOLDER(Keys.COPYRIGHT_HOLDER, Row::getCopyrightHolder, Row::setCopyrightHolder),

    /** The format extent. */
    FORMAT_EXTENT(Keys.FORMAT_EXTENT, Row::getFormatExtent, Row::setFormatExtent),

    /** The format medium. */
    FORMAT_MEDIUM(Keys.FORMAT_MEDIUM, Row::getFormatMedium, Row::setFormatMedium),

    /** The repository. */
    REPOSITORY(Keys.REPOSITORY, Row::getRepository, Row::setRepository),

    /** The local rights statement. */
    LOCAL_RIGHTS(Keys.RIGHTS_STATEMENT_LOCAL, Row::getLocalRights, Row::setLocalRights),

    /** The rights contact. */
    RIGHTS_CONTACT(Keys.RIGHTS_CONTACT, Row::getRightsContact, Row::setRightsContact),

    /** The program. */
    PROGRAM(Keys.PROGRAM, Row::getProgram, Row::setProgram),

    /** The editor. */
    EDITOR(Keys.EDITOR, Row::getEditor, Row::setEditor),

    /** The publisher. */
    PUBLISHER(Keys.PUBLISHER, Row::getPublisher, Row::setPublisher),

    /** The creator. */
    CREATOR(Keys.CREATOR, Row::getCreator, Row::setCreator),

    /** The type of resource. */
    TYPE_OF_RESOURCE(Keys.TYPE_OF_RESOURCE, Row::getTypeOfResource, Row::setTypeOfResource),

    /** The place of origin. */
    PLACE_OF_ORIGIN(Keys.PLACE_OF_ORIGIN, Row::getPlaceOfOrigin, Row::setPlaceOfOrigin),

    /** The genre. */
    GENRE(Keys.GENRE, Row::getGenre, Row::setGenre),

    /** The subject. */
    SUBJECT(Keys.SUBJECT, Row::getSubject, Row::setSubject),

    /** The name subject. */
    SUBJECT_NAME(Keys.SUBJECT_NAME, Row::getSubjectName, Row::setSubjectName),

    /** The geographic subject. */
    SUBJECT_GEO(Keys.SUBJECT_GEO, Row::getSubjectGeo, Row::setSubjectGeo),

    /** The temporal subject. */
    SUBJECT_TEMPORAL(Keys.SUBJECT_TEMPORAL, Row::getSubjectTemporal, Row::setSubjectTemporal),

    /** The topical subject. */
    SUBJECT_TOPIC(Keys.SUBJECT_TOPIC, Row::getSubjectTopic, Row::setSubjectTopic),

    /** The language. */
    LANGUAGE(Keys.LANGUAGE, Row::getLanguage, Row::setLanguage),

    /** The summary. */
    SUMMARY(Keys.SUMMARY, Row::getSummary, Row::setSummary),

    /** The IIIF manifest URL. */
    MANIFEST_URL(Keys.IIIF_MANIFEST_URL, row -> row.getManifestURL().map(URL::toString), (row, value) -> row
            .setManifestURL(url(Keys.IIIF_MANIFEST_URL, value)));

    /**
     * Mapping entries whose names differ from the column they describe. Other entries describe the column with the
     * same name.
     */
    private static final Map<String, RowColumn> RENAMED_ENTRIES = Map.of("Alternate Title", ALT_TITLE_OTHER);

    /** The characters ignored when a header is matched to a column. */
    private static final Pattern IGNORED = Pattern.compile("[\\s._-]");

    /** The start of a message about a column's invalid value. */
    private static final String THE_COLUMN = "The '";

    /** Reads and writes a row's JSON. */
    private static final Jsonb JSONB = Jsonb.builder().build();

    /** The column's name. */
    private final String myName;

    /** Gets the column's value from a row, as text. */
    private final Function<Row, Optional<String>> myGetter;

    /** Sets the column's value on a row from text. */
    private final BiConsumer<Row, String> mySetter;

    /** Whether the column's value is written to JSON as a number. */
    private final boolean isNumeric;

    /**
     * Creates a text column.
     *
     * @param aName The column's name
     * @param aGetter Gets the column's value from a row, as text
     * @param aSetter Sets the column's value on a row from text
     */
    RowColumn(final String aName, final Function<Row, Optional<String>> aGetter,
            final BiConsumer<Row, String> aSetter) {
        this(aName, aGetter, aSetter, false);
    }

    /**
     * Creates a column.
     *
     * @param aName The column's name
     * @param aGetter Gets the column's value from a row, as text
     * @param aSetter Sets the column's value on a row from text
     * @param aNumeric Whether the column's value is written to JSON as a number
     */
    RowColumn(final String aName, final Function<Row, Optional<String>> aGetter,
            final BiConsumer<Row, String> aSetter, final boolean aNumeric) {
        myName = aName;
        myGetter = aGetter;
        mySetter = aSetter;
        isNumeric = aNumeric;
    }

    /**
     * Gets the column's name.
     *
     * @return The column's name
     */
    String getName() {
        return myName;
    }

    /**
     * Finds the column for each of a CSV file's headers, using the library's mapping of alternative headers.
     *
     * @param aHeaders A CSV file's headers
     * @return The column for each header, with {@code null} for a header that isn't a column
     */
    static RowColumn[] forHeaders(final List<String> aHeaders) {
        final RowColumn[] columns = new RowColumn[aHeaders.size()];

        for (int index = 0; index < columns.length; index++) {
            columns[index] = HeaderLookup.COLUMNS.get(normalize(aHeaders.get(index)));
        }

        return columns;
    }

    /**
     * Creates a row from a CSV record's values. Values are trimmed; a blank value doesn't replace a value an earlier
     * column set, which matters when two headers map to the same column.
     *
     * @param aColumns The column for each value, as {@link #forHeaders(List)} finds them
     * @param aValues A CSV record's values
     * @return A row
     * @throws IllegalArgumentException If a numeric or URL column's value isn't valid
     */
    static Row toRow(final RowColumn[] aColumns, final List<String> aValues) {
        final Row row = new Row();

        for (int index = 0; index < aColumns.length && index < aValues.size(); index++) {
            final RowColumn column = aColumns[index];
            final String value = aValues.get(index).trim();

            if (column != null && (!value.isEmpty() || column.myGetter.apply(row).isEmpty())) {
                column.set(row, value);
            }
        }

        return row;
    }

    /**
     * Writes a row as JSON, with the columns that have values in this enum's order.
     *
     * @param aRow A row
     * @param aPretty Whether to indent the JSON
     * @return The row's JSON
     */
    static String toJSON(final Row aRow, final boolean aPretty) {
        final StringWriter text = new StringWriter();

        try (JsonWriter writer = JSONB.writer(text)) {
            writer.pretty(aPretty);
            writer.beginObject();

            for (final RowColumn column : values()) {
                column.myGetter.apply(aRow).ifPresent(value -> {
                    writer.name(column.myName);

                    if (column.isNumeric) {
                        writer.value(Long.parseLong(value));
                    } else {
                        writer.value(value);
                    }
                });
            }

            writer.endObject();
        }

        return text.toString();
    }

    /**
     * Reads a row from the JSON {@link #toJSON(Row, boolean)} writes.
     *
     * @param aJson A row's JSON
     * @return The row
     * @throws IllegalArgumentException If the JSON names an unknown column or has an invalid value
     */
    static Row fromJSON(final String aJson) {
        final Row row = new Row();

        try (JsonReader reader = JSONB.reader(aJson)) {
            reader.beginObject();

            while (reader.hasNextField()) {
                final String name = reader.nextField();
                final RowColumn column = HeaderLookup.BY_NAME.get(name);

                if (column == null) {
                    throw new IllegalArgumentException("Unknown CSV row column: " + name);
                }

                column.set(row, reader.currentToken() == JsonReader.Token.NUMBER
                        ? reader.readDecimal().toPlainString() : reader.readString());
            }

            reader.endObject();
        }

        return row;
    }

    /**
     * Sets this column's value on a row.
     *
     * @param aRow A row
     * @param aValue The value, as text
     */
    private void set(final Row aRow, final String aValue) {
        mySetter.accept(aRow, aValue);
    }

    /**
     * Normalizes a header for matching: lower case, without spaces, dots, dashes, or underscores.
     *
     * @param aHeader A header
     * @return The normalized header
     */
    private static String normalize(final String aHeader) {
        return IGNORED.matcher(aHeader).replaceAll("").toLowerCase(Locale.ROOT);
    }

    /**
     * Gets a number as text.
     *
     * @param aNumber A number, which may be empty
     * @return The number's text, if there is a number
     */
    private static Optional<String> text(final OptionalInt aNumber) {
        return aNumber.isPresent() ? Optional.of(Integer.toString(aNumber.getAsInt())) : Optional.empty();
    }

    /**
     * Parses a numeric column's value. A blank value is zero, meaning there's no value.
     *
     * @param aName The column's name
     * @param aValue The value
     * @return The number
     * @throws IllegalArgumentException If the value isn't a whole number
     */
    private static int integer(final String aName, final String aValue) {
        if (aValue.isBlank()) {
            return 0;
        }

        try {
            return Integer.parseInt(aValue.trim());
        } catch (final NumberFormatException details) {
            throw new IllegalArgumentException(THE_COLUMN + aName + "' value isn't a whole number: " + aValue, details);
        }
    }

    /**
     * Parses a URL column's value. A blank value means there's no URL.
     *
     * @param aName The column's name
     * @param aValue The value
     * @return The URL, or {@code null} if the value is blank
     * @throws IllegalArgumentException If the value isn't a valid URL
     */
    private static URL url(final String aName, final String aValue) {
        if (aValue.isBlank()) {
            return null;
        }

        try {
            return URI.create(aValue.trim()).toURL();
        } catch (final IllegalArgumentException | MalformedURLException details) {
            throw new IllegalArgumentException(THE_COLUMN + aName + "' value isn't a valid URL: " + aValue, details);
        }
    }

    /**
     * Finds columns by name and by header, loading the library's mapping of alternative headers the first time it's
     * needed.
     */
    private static final class HeaderLookup {

        /** The columns by name. */
        private static final Map<String, RowColumn> BY_NAME = byName();

        /** The columns by normalized header, including the mapping's alternative headers. */
        private static final Map<String, RowColumn> COLUMNS = byHeader();

        /**
         * Prevents instantiation of this holder.
         */
        private HeaderLookup() {
            // This intentionally left empty
        }

        /**
         * Lists the columns by name.
         *
         * @return The columns by name
         */
        private static Map<String, RowColumn> byName() {
            final Map<String, RowColumn> columns = new HashMap<>();

            for (final RowColumn column : values()) {
                columns.put(column.myName, column);
            }

            return Map.copyOf(columns);
        }

        /**
         * Lists the columns by normalized header: each column's own name, then each mapping entry that describes a
         * column, with that entry's alternative headers.
         *
         * @return The columns by normalized header
         * @throws UncheckedIOException If the library's mapping can't be read
         */
        private static Map<String, RowColumn> byHeader() {
            final Map<String, RowColumn> byNormalizedName = new HashMap<>();
            final Map<String, RowColumn> columns = new HashMap<>();
            final Mapping mapping;

            for (final RowColumn column : values()) {
                byNormalizedName.put(normalize(column.myName), column);
            }

            columns.putAll(byNormalizedName);

            try {
                mapping = new Mapping();
            } catch (final IOException details) {
                throw new UncheckedIOException(details);
            }

            for (final String entry : mapping.getKeys()) {
                final RowColumn column = RENAMED_ENTRIES.getOrDefault(entry, byNormalizedName.get(normalize(entry)));

                if (column != null) {
                    columns.putIfAbsent(normalize(entry), column);
                    mapping.findByKey(entry).forEach(alias -> columns.putIfAbsent(normalize(alias), column));
                }
            }

            return Map.copyOf(columns);
        }
    }
}
