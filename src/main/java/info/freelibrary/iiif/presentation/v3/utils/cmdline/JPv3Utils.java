
package info.freelibrary.iiif.presentation.v3.utils.cmdline;

import static info.freelibrary.util.Constants.*;
import static org.slf4j.Logger.ROOT_LOGGER_NAME;

import ch.qos.logback.classic.Level;
import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationCollection;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.jsonb.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.iiif.presentation.v3.utils.csv.Keys;
import info.freelibrary.iiif.presentation.v3.utils.csv.Row;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.warnings.Checkstyle;
import info.freelibrary.util.warnings.PMD;
import io.avaje.json.JsonEofException;
import io.avaje.json.JsonException;
import io.avaje.json.JsonReader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileTypeDetector;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Utility class for working with IIIF Presentation JSON files.
 */
@SuppressWarnings({ PMD.EXCESSIVE_IMPORTS })
public final class JPv3Utils {

    /** A logger for the JPv3Utils class. */
    private static final Logger LOGGER = LoggerFactory.getLogger(JPv3Utils.class, MessageCodes.BUNDLE);

    /**
     * Creates a new JPv3Utils.
     */
    private JPv3Utils() {
        // This is intentionally left empty
    }

    /**
     * Closes an {@link AutoCloseable} quietly.
     *
     * @param aCloseable An {@link AutoCloseable} to close
     */
    @SuppressWarnings({ PMD.AVOID_CATCHING_GENERIC_EXCEPTION })
    public static void closeQuietly(final AutoCloseable aCloseable) {
        if (aCloseable != null) {
            try {
                aCloseable.close();
            } catch (final Exception ignored) {
                // This is intentionally ignored
            }
        }
    }

    /**
     * Checks if a path represents a CSV file.
     *
     * @param aPath A path to check
     * @return True if the path is a CSV file; else, false
     */
    public static boolean isCSV(final Path aPath) {
        final Path fileName = aPath.getFileName(); // Throw NPE instead of handling nulls

        if (fileName != null) {
            final String name = fileName.toString();
            return name.endsWith(JPv3.CSV_EXT) && !name.startsWith(PERIOD);
        }

        return false;
    }

    /**
     * Sets the default log level for the supplied logger's root logger.
     *
     * @param aLogger The logger on which to set the supplied level
     * @param aLogLevel The desired log level
     */
    public static void setLogLevel(final Logger aLogger, final String aLogLevel) {
        final ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger) aLogger.getLoggerImpl();
        final ch.qos.logback.classic.Logger rootLogger = logger.getLoggerContext().getLogger(ROOT_LOGGER_NAME);
        final Level currentLevel = rootLogger.getLevel();
        final Level newLevel;

        if (aLogLevel.isBlank()) {
            newLevel = Level.DEBUG;
        } else {
            newLevel = Level.toLevel(aLogLevel.trim().toUpperCase(Locale.ENGLISH), Level.DEBUG);
        }

        rootLogger.setLevel(newLevel);
        LOGGER.debug(MessageCodes.JPA_186, currentLevel, rootLogger.getEffectiveLevel());
    }

    /**
     * Quickly finds a JSON property value.
     *
     * @param aFilePath A path to a JSON file
     * @param aKey A JSON property key
     * @return The optional property value, which will be empty if no value was found
     * @throws IOException If there is trouble parsing the JSON in the supplied file
     */
    public static Optional<String> findValue(final Path aFilePath, final String aKey) throws IOException {
        try (InputStream inStream = Files.newInputStream(aFilePath);
                JsonReader reader = IIIFJsonb.standard().reader(inStream)) {
            return findValue(reader, aKey);
        } catch (final JsonEofException details) {
            return Optional.empty(); // An empty file has no values
        } catch (final JsonException details) {
            throw new IOException(details.getMessage(), details);
        }
    }

    /**
     * Determines if the provided row represents a collection by checking its object type or resource type against a
     * defined collection key.
     *
     * @param aRow The row to evaluate, containing potential object and resource type data
     * @return {@code true} if the row represents a collection, otherwise {@code false}
     */
    public static boolean isCollection(final Row aRow) {
        final Optional<String> objectType = Objects.requireNonNull(aRow).getObjectType();
        final Optional<String> resourceType;

        if (objectType.isPresent() && Keys.COLLECTION.equalsIgnoreCase(objectType.get())) {
            return true;
        }

        // We include IIIF Collections (which may be considered a "work" in another context: e.g., a periodical issue).
        resourceType = aRow.getResourceType();
        return resourceType.isPresent() && Keys.COLLECTION.equalsIgnoreCase(resourceType.get());
    }

    /**
     * Determines if the provided row represents a manifest by checking its object type against a defined manifest key.
     *
     * @param aRow The row to evaluate, containing potential object type data
     * @return {@code true} if the row represents a manifest, otherwise {@code false}
     */
    public static boolean isManifest(final Row aRow) {
        final AtomicBoolean isManifest = new AtomicBoolean(false);

        Objects.requireNonNull(aRow).getObjectType().ifPresent(objectType -> {
            if (Keys.WORK.equalsIgnoreCase(objectType)) {
                isManifest.set(true);

                // We allow for the work designation to be overridden by a resource type of "collection".
                aRow.getResourceType().ifPresent(resourceType -> {
                    if (Keys.COLLECTION.equalsIgnoreCase(resourceType)) {
                        isManifest.set(false);
                    }
                });
            }
        });

        return isManifest.get();
    }

    /**
     * Reads a particular IIIF Presentation JSON file of the supplied type.
     *
     * @param aPath A path to a JSON IIIF Presentation file
     * @param aType A type of IIIF Presentation file
     * @return The contents of the supplied file
     * @throws IOException If there is trouble reading the JSON source file
     */
    public static String read(final Path aPath, final String aType) throws IOException {
        final String content = Files.readString(aPath);
        return switch (aType) {
            case ResourceTypes.MANIFEST -> readValue(content, Manifest.class);
            case ResourceTypes.COLLECTION -> readValue(content, Collection.class);
            case ResourceTypes.ANNOTATION -> readValue(content, Annotation.class);
            case ResourceTypes.ANNOTATION_COLLECTION -> readValue(content, AnnotationCollection.class);
            case ResourceTypes.ANNOTATION_PAGE -> readValue(content, AnnotationPage.class);
            default -> LOGGER.getMessage(LOGGER.getMessage(MessageCodes.JPA_159, aType));
        };
    }

    /**
     * Gets the object type from a row in map form.
     *
     * @param aRow A row of data
     * @return The object type
     */
    public static String getObjectType(final Map<String, String> aRow) {
        return Objects.requireNonNull(aRow).get(Keys.OBJECT_TYPE) == null
          ? aRow.get(Keys.OBJECT_TYPE.replaceAll("(?<!^)([A-Z])", " $1"))
          : aRow.get(Keys.OBJECT_TYPE); // A poor man's @JsonAlias
    }

    /**
     * Gets the resource type from the supplied row, without using the mapping that the Row class does. This is
     * something that will be able to be removed once the more dynamic mapping has been implemented.
     *
     * @param aRow A CSV row
     * @return The resource type
     */
    public static String getResourceType(final Map<String, String> aRow) {
        final String resourceType = Objects.requireNonNull(aRow).get(Keys.RESOURCE_TYPE);
        final String iiifResourceType = aRow.get("IIIF Object Type");
        return resourceType != null ? resourceType : iiifResourceType; // Another poor man's @JsonAlias
    }

    /**
     * Reads a IIIF Presentation resource and returns its string form.
     *
     * @param aJson The resource's JSON
     * @param aClass The resource's class
     * @return The resource's string form
     */
    private static String readValue(final String aJson, final Class<?> aClass) {
        return IIIFJsonb.standard().type(aClass).fromJson(aJson).toString();
    }

    /**
     * Searches the value at the reader's position, depth first in document order, for the first property with the
     * supplied key.
     *
     * @param aReader A JSON reader positioned at a value
     * @param aKey A JSON property key
     * @return The property's value, which will be empty if it wasn't found or isn't a string, number or boolean
     */
    private static Optional<String> findValue(final JsonReader aReader, final String aKey) {
        switch (aReader.currentToken()) {
            case BEGIN_OBJECT -> {
                return findInObject(aReader, aKey);
            }
            case BEGIN_ARRAY -> {
                return findInArray(aReader, aKey);
            }
            default -> {
                aReader.skipValue();
                return Optional.empty();
            }
        }
    }

    /**
     * Searches the object at the reader's position for the first property with the supplied key.
     *
     * @param aReader A JSON reader positioned at an object
     * @param aKey A JSON property key
     * @return The property's value, which will be empty if it wasn't found or isn't a string, number or boolean
     */
    private static Optional<String> findInObject(final JsonReader aReader, final String aKey) {
        aReader.beginObject();

        while (aReader.hasNextField()) {
            if (aKey.equals(aReader.nextField())) {
                return Optional.ofNullable(readScalar(aReader));
            }

            final Optional<String> value = findValue(aReader, aKey);

            if (value.isPresent()) {
                return value;
            }
        }

        aReader.endObject();
        return Optional.empty();
    }

    /**
     * Searches the array at the reader's position for the first property with the supplied key.
     *
     * @param aReader A JSON reader positioned at an array
     * @param aKey A JSON property key
     * @return The property's value, which will be empty if it wasn't found or isn't a string, number or boolean
     */
    private static Optional<String> findInArray(final JsonReader aReader, final String aKey) {
        aReader.beginArray();

        while (aReader.hasNextElement()) {
            final Optional<String> value = findValue(aReader, aKey);

            if (value.isPresent()) {
                return value;
            }
        }

        aReader.endArray();
        return Optional.empty();
    }

    /**
     * Reads a string, number or boolean value as a string. Any other value is skipped.
     *
     * @param aReader A JSON reader positioned at a value
     * @return The value as a string, or null if it isn't a string, number or boolean
     */
    private static String readScalar(final JsonReader aReader) {
        return switch (aReader.currentToken()) {
            case STRING -> aReader.readString();
            case NUMBER -> aReader.readDecimal().toString();
            case BOOLEAN -> String.valueOf(aReader.readBoolean());
            default -> {
                aReader.skipValue();
                yield null;
            }
        };
    }

    /**
     * A small file type detector that recognizes ZIP archives, CSV files, and other file types.
     */
    public static class JPv3FileDetector extends FileTypeDetector {

        /** The ZIP magic number. */
        private static final int ZIP_MAGIC = 0x504B0304;

        /** The header size. */
        private static final int HEADER_SIZE = 4;

        @Override
        @SuppressWarnings({ PMD.CYCLOMATIC_COMPLEXITY, Checkstyle.BOOLEAN_EXPR_COMPLEXITY,
            "BooleanExpressionComplexity" })
        public final String probeContentType(final Path aPath) throws IOException {
            // Check the file at the supplied path for the ZIP magic number
            try (InputStream inStream = Files.newInputStream(aPath)) {
                final byte[] header = new byte[4];
                final int bytesRead = inStream.read(header);

                if (bytesRead == HEADER_SIZE) {
                    final int magicNum = ((header[0] & 0xFF) << 24) | ((header[1] & 0xFF) << 16) |
                            ((header[2] & 0xFF) << 8) | (header[3] & 0xFF);

                    if (magicNum == ZIP_MAGIC) {
                        return MediaType.APPLICATION_ZIP.toString();
                    }
                }
            }

            try (BufferedReader reader = Files.newBufferedReader(aPath, StandardCharsets.UTF_8)) {
                int linesChecked = 0;
                String line;

                while ((line = reader.readLine()) != null && linesChecked < 10) {
                    // Skip empty lines at the top of the file
                    if ((line = line.trim()).isEmpty()) {
                        continue;
                    }

                    linesChecked++;

                    // Common CSV delimiters
                    if (line.contains(",") || line.contains("\t") || line.contains(";") || line.contains("|")) {
                        return MediaType.TEXT_CSV.toString();
                    }

                    // If we encounter non‑printable characters, bail out -- it's likely binary.
                    if (!line.chars().allMatch(ch -> ch >= 32 && ch <= 126 || ch == '\r' || ch == '\n')) {
                        break;
                    }
                }
            }

            return null;
        }
    }
}
