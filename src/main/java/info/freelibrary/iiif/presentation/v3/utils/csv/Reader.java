
package info.freelibrary.iiif.presentation.v3.utils.csv;

import static info.freelibrary.iiif.presentation.v3.utils.cmdline.JPv3.CSV_EXT;
import static info.freelibrary.iiif.presentation.v3.utils.cmdline.JPv3.ZIP_EXT;
import static info.freelibrary.util.Constants.*;

import de.siegmar.fastcsv.reader.CloseableIterator;
import de.siegmar.fastcsv.reader.CsvReader;
import de.siegmar.fastcsv.reader.CsvRecord;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.iiif.presentation.v3.utils.cmdline.JPv3Utils;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** The reader class provides functionality to read CSV files. */
public class Reader {

    /** The logger for this class. */
    private static final Logger LOGGER = LoggerFactory.getLogger(Reader.class, MessageCodes.BUNDLE);

    /**
     * Builds the CSV readers, as lenient as the Jackson reader was: records may have more or fewer fields than the
     * header, and characters may follow a closing quote.
     */
    private static final CsvReader.CsvReaderBuilder CSV = CsvReader.builder().detectBomHeader(true)
            .allowExtraFields(true).allowMissingFields(true).allowExtraCharsAfterClosingQuote(true);

    /**
     * Creates a new CSV reader.
     */
    public Reader() {
        // This is intentionally left empty
    }

    /**
     * Processes a stream of file paths and produces a combined stream of rows contained in those files.
     *
     * @param aStream A stream of {@link Path} objects representing file paths to be read
     * @return A {@link Stream} of {@link Row} objects representing the parsed content of the files
     */
    public Stream<Row> rows(final Stream<Path> aStream) {
        return Objects.requireNonNull(aStream).flatMap(this::rows);
    }

    /**
     * Processes a single file path and returns a stream of rows parsed from the file. Supports reading CSV files
     * directly or extracting and processing files from ZIP archives or directories containing CSV files.
     *
     * @param aPath A {@link Path} object representing the file path to be processed. This can be a path to a single CSV
     *        file, a directory containing CSV files, or a ZIP archive containing CSV files
     * @return A {@link Stream} of {@link Row} objects representing the parsed rows from the given file or files. An
     *         empty stream is returned if an error occurs during processing or if no valid CSV files are found
     */
    @SuppressWarnings({ "PMD.CloseResource" })
    public Stream<Row> rows(final Path aPath) {
        final String fileName = aPath.toString();

        if (!fileName.endsWith(CSV_EXT)) {
            try {
                if (Files.isDirectory(aPath)) {
                    final List<Path> files;

                    try (Stream<Path> paths = Files.walk(aPath)) {
                        files = paths.filter(Files::isRegularFile).filter(JPv3Utils::isCSV).toList();
                    } // Closes the walk stream, but we can still stream from our 'files' list

                    return files.stream().flatMap(this::rows);
                } else if (fileName.endsWith(ZIP_EXT)) {
                    // Lazily streams rows from ZIP and ensures resources are closed when the returned stream is closed
                    final FileSystem fileSystem = FileSystems.newFileSystem(aPath, (ClassLoader) null);

                    try {
                        final Stream<Path> paths = Files.walk(fileSystem.getPath(SLASH)).filter(Files::isRegularFile);
                        return paths.filter(JPv3Utils::isCSV).flatMap(this::rows).onClose(() -> {
                            JPv3Utils.closeQuietly(paths);
                            JPv3Utils.closeQuietly(fileSystem);
                        });
                    } catch (final IOException details) {
                        JPv3Utils.closeQuietly(fileSystem);

                        LOGGER.error(details, details.getMessage());
                        return Stream.empty();
                    }
                }
            } catch (final IOException details) {
                LOGGER.error(details, details.getMessage());
                return Stream.empty();
            }
        }

        try {
            final CsvReader<CsvRecord> csv = CSV.ofCsvRecord(aPath, StandardCharsets.UTF_8);
            final CloseableIterator<CsvRecord> records = csv.iterator();

            if (!records.hasNext()) {
                JPv3Utils.closeQuietly(csv);
                return Stream.empty();
            }

            // The first record holds the headers, which tell us the column of each field
            final RowColumn[] columns = RowColumn.forHeaders(records.next().getFields());
            final Iterator<Row> rows = new Iterator<>() {

                @Override
                public boolean hasNext() {
                    return records.hasNext();
                }

                @Override
                public Row next() {
                    return RowColumn.toRow(columns, records.next().getFields());
                }
            };

            // Ensure we close the CSV reader (which closes the underlying file) when the stream closes
            return StreamSupport.stream(Spliterators.spliteratorUnknownSize(rows, 0), false)
                    .onClose(() -> JPv3Utils.closeQuietly(csv));
        } catch (final IOException details) {
            LOGGER.error(details, details.getMessage());
            return Stream.empty();
        }
    }
}
