
package info.freelibrary.iiif.presentation.v3.utils.csv;

import static info.freelibrary.iiif.presentation.v3.ResourceTypes.IMAGE;
import static info.freelibrary.iiif.presentation.v3.ResourceTypes.IMAGE_SERVICE_2;
import static info.freelibrary.util.ThrowingConsumer.uncheck;
import static java.nio.charset.StandardCharsets.UTF_8;

import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.id.Minter;
import info.freelibrary.iiif.presentation.v3.id.MinterFactory;
import info.freelibrary.iiif.presentation.v3.services.ImageService;
import info.freelibrary.iiif.presentation.v3.services.ImageService2;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.iiif.presentation.v3.utils.cmdline.JPv3Utils;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.warnings.JDK;
import info.freelibrary.util.warnings.PMD;
import org.mapdb.DB;
import org.mapdb.DBMaker;
import org.mapdb.HTreeMap;
import org.mapdb.Serializer;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * A mapper for reading CSV data and mapping it into a local database.
 */
@SuppressWarnings({ PMD.EXCESSIVE_IMPORTS, PMD.COUPLING_BETWEEN_OBJECTS })
public class Mapper {

    /** The logger for this class. */
    private static final Logger LOGGER = LoggerFactory.getLogger(Mapper.class, MessageCodes.BUNDLE);

    /** The name of the database file, in its own private temporary directory. */
    private static final String DB_FILE_NAME = "mapper.db";

    /** File extension for IIIF (International Image Interoperability Framework) JSON files. */
    private static final String JSON_EXT = ".json";

    /** A minimum number of thumbnails needed to generate a random index. */
    private static final int THUMBNAIL_COUNT = 4;

    /** Thread-local random number generator for generating unique indices. */
    private final ThreadLocalRandom myIndexGenerator = ThreadLocalRandom.current();

    /** The data map for this class. */
    private final HTreeMap<String, String> myCsvData;

    /** Index of ParentID -> Set of ItemIDs (children). */
    private final HTreeMap<String, Set<String>> myParents;

    /** Index of ItemID -> ObjectType. */
    private final HTreeMap<String, Set<String>> myObjTypes;

    /** Index of child IDs. */
    private final Set<String> myChildren;

    /** The output ZIP file for the mapped data. */
    private final Path myOutputFile;

    /** The builder for the IIIF Presentation API v3 resources. */
    private final Builder myBuilder;

    /** The private temporary directory that holds the database file. */
    private final Path myDatabaseDir;

    /** The database for the CSV data. */
    private final DB myDatabase;

    /** The ZipWriter for writing the mapped data to a ZIP file. */
    private final ZipWriter myZipWriter;

    /**
     * Creates a new CSV mapper.
     *
     * @param aCsvStream A CSV to read in and map
     * @param aOutputFile A file to write the mapped data to
     * @throws MappingException If there is trouble mapping the CSV data
     * @throws IOException If there is trouble reading the CSV file
     */
    @SuppressWarnings({ JDK.UNCHECKED }) // Warnings for the Serializer.JAVA
    public Mapper(final Stream<Path> aCsvStream, final Path aOutputFile) throws MappingException, IOException {
        final Reader reader = new Reader();

        // Only the owner can open this directory, so other local users can't read the CSV data in the database
        myDatabaseDir = Files.createTempDirectory("jpv3-");
        myDatabaseDir.toFile().deleteOnExit();

        // Auto-close the database via the db's config options, but also provide a manual close() method below
        myDatabase = createDatabase(myDatabaseDir.resolve(DB_FILE_NAME));

        myOutputFile = Objects.requireNonNull(aOutputFile, LOGGER.getMessage(MessageCodes.JPA_171));
        myZipWriter = new ZipWriter(myOutputFile);

        // Initialize our internal mapping database
        myCsvData = myDatabase.hashMap("csv_data", Serializer.STRING, Serializer.STRING).createOrOpen();
        myParents = myDatabase.hashMap("parents", Serializer.STRING, Serializer.JAVA).createOrOpen();
        myObjTypes = myDatabase.hashMap("obj_types", Serializer.STRING, Serializer.JAVA).createOrOpen();
        myChildren = myDatabase.hashSet("children", Serializer.STRING).createOrOpen();

        // Read the source file(s) and populate the database's indices
        reader.rows(aCsvStream).filter(Objects::nonNull).forEach(uncheck(row -> {
            final String rowID = row.getItemID().orElse(UUID.randomUUID().toString());
            final String rowValue = RowColumn.toJSON(row, false);

            // Create the main data index, which uses ID as the index's key
            myCsvData.put(rowID, rowValue);

            // Create an index that supports child lookup by parent ID
            row.getParentID().ifPresent(parentID -> {
                final Set<String> idSet = myParents.compute(parentID,
                        (key, existing) -> Objects.requireNonNullElseGet(existing, LinkedHashSet::new));

                LOGGER.trace(MessageCodes.JPA_165, rowID,
                        row.getObjectType().isPresent() ? row.getObjectType().get() : "UNKNOWN", parentID);

                idSet.add(rowID);
                myParents.put(parentID, idSet);

                // Record that this ID is a child so we can know this without knowing its parent ID
                myChildren.add(rowID);
            });

            // Create an index that supports lookup by object type
            row.getObjectType().ifPresent(objectType -> {
                final Set<String> idSet = myObjTypes.compute(objectType,
                        (key, existing) -> Objects.requireNonNullElseGet(existing, LinkedHashSet::new));

                LOGGER.trace(MessageCodes.JPA_166, rowID, objectType);

                idSet.add(rowID);
                myObjTypes.put(objectType, idSet);
            });
        }));

        myBuilder = new Builder();
    }

    /**
     * Gets the result of the mapping.
     *
     * @param aServer The server to which the mapped data will be published
     * @param aImageServer The image server from which images are served
     * @return The result of the mapping
     * @throws MappingException If there is trouble mapping the CSV data
     * @throws IOException If there is trouble reading the CSV file
     */
    public int map(final URI aServer, final URI aImageServer) throws MappingException, IOException {
        final List<String> collections = myObjTypes.getOrDefault(Keys.COLLECTION, Set.of()).stream()
                .filter(id -> !myChildren.contains(id)).toList();
        final int result;

        myBuilder.setServer(aServer).setImageServer(aImageServer);

        // Check to see if our CSV data has any collections, our highest level in the hierarchy
        if (!collections.isEmpty()) {
            result = mapCollections(collections).toFile().exists() ? 0 : -1;
        } else {
            final List<String> works = myObjTypes.getOrDefault(Keys.WORK, Set.of()).stream().toList();
            result = !works.isEmpty() ? 0 : -1; // FIXME
        }

        close();
        return result;
    }

    /**
     * Maps the CSV data for collections.
     *
     * @param aCollectionList A set of collection IDs
     * @return A ZIP file containing the mapped collection data
     * @throws MappingException If there is trouble mapping the CSV data
     * @throws IOException If there is trouble reading the CSV file
     */
    @SuppressWarnings({ PMD.COGNITIVE_COMPLEXITY })
    protected Path mapCollections(final List<String> aCollectionList) throws MappingException, IOException {
        LOGGER.debug(MessageCodes.JPA_167, aCollectionList.size());

        // Descend through the CSV data, starting at the collections
        for (final String collectionID : aCollectionList) {
            final Row collectionRow = RowColumn.fromJSON(myCsvData.get(collectionID));
            LOGGER.debug(MessageCodes.JPA_168, collectionID);

            // Build the collection document from a CSV data row
            final Collection collection = myBuilder.build(collectionRow);
            final Set<String> childIDs;

            if ((childIDs = myParents.get(collectionID)) != null) {
                LOGGER.debug(MessageCodes.JPA_169, childIDs.size(), collectionID);

                // Cycle through the children (they may be child collections or manifests)
                for (final String childID : childIDs) {
                    final Row childRow = RowColumn.fromJSON(myCsvData.get(childID));
                    LOGGER.debug(MessageCodes.JPA_170, childID);

                    // Check that there is an object type for the child row
                    childRow.getObjectType().orElseThrow(() -> new MappingException(MessageCodes.JPA_172));

                    if (JPv3Utils.isCollection(childRow)) {
                        final Collection childCollection = myBuilder.build(childRow);

                        // Add the child collection to its parent and fully map it, too
                        collection.getItems().add(new Collection.Item(childCollection));
                        mapCollections(List.of(childRow.getItemID().orElseThrow()));
                    } else if (JPv3Utils.isManifest(childRow)) {
                        final List<Manifest> manifests = mapManifests(List.of(childID));
                        final List<Collection.Item> items = collection.getItems();

                        manifests.forEach(manifest -> items.add(new Collection.Item(manifest)));
                    }
                }
            }

            // If collection doesn't have a thumbnail, use one of its items'
            if (collection.getThumbnails().isEmpty()) {
                final List<Collection.Item> items = collection.getItems();
                final int index = getRandomIndex(items.size());

                if (index >= 0) {
                    items.get(index).getThumbnails().stream().findFirst()
                            .ifPresent(thumbnail -> collection.getThumbnails().add(thumbnail.copy()));
                }
            }

            myZipWriter.writeFile(URLEncoder.encode(collectionID, UTF_8) + JSON_EXT, collection.toString());
        }

        return myOutputFile;
    }

    /**
     * Maps a list of manifest identifiers into a list of {@code Manifest} objects by processing the input data and
     * constructing the corresponding manifest instances. Each manifest is generated by reading associated data, mapping
     * it to manifest properties, and attaching related canvases. The result includes JSON serialization of each
     * manifest.
     *
     * @param aManifestList the list of manifest identifiers to be processed and mapped
     * @return a list of {@code Manifest} objects corresponding to the provided identifiers
     * @throws MappingException if there is a problem during the mapping process
     * @throws IOException if there is a problem accessing the data for manifests
     */
    protected List<Manifest> mapManifests(final List<String> aManifestList) throws MappingException, IOException {
        final List<Manifest> manifests = new ArrayList<>();

        for (final String manifestID : aManifestList) {
            final Row row = RowColumn.fromJSON(myCsvData.get(manifestID));
            final String id = myBuilder.getID(manifestID, ResourceTypes.MANIFEST);
            final Minter minter = MinterFactory.getMinter(id);
            final Manifest manifest = myBuilder.build(row, minter);
            final List<Canvas> canvases = manifest.getCanvases();

            // Simple manifests will have canvases already, but complex ones will need additional mapping
            if (canvases.isEmpty()) {
                canvases.addAll(mapCanvases(manifestID, minter));
            }

            // Create a manifest-level thumbnail if it doesn't already exist
            if (manifest.getThumbnails().isEmpty()) {
                getRandomCanvas(canvases).flatMap(canvas -> canvas.getThumbnails().stream().findFirst())
                        .ifPresent(thumbnail -> manifest.getThumbnails().add(thumbnail.copy()));
            }

            manifests.add(manifest);
            myZipWriter.writeFile(URLEncoder.encode(manifestID, UTF_8) + JSON_EXT, manifest.toString());
        }

        return manifests;
    }

    /**
     * Maps canvases for a given manifest by processing and constructing canvas objects using the provided manifest ID
     * and minter.
     *
     * @param aManifestID The manifest ID for which canvases are being mapped
     * @param aMinter A minter used for generating unique identifiers for the canvas objects
     * @return A list of canvases associated with the specified manifest
     */
    @SuppressWarnings({ PMD.COGNITIVE_COMPLEXITY, PMD.AVOID_DEEPLY_NESTED_IF_STMTS })
    protected List<Canvas> mapCanvases(final String aManifestID, final Minter aMinter) {
        final List<Canvas> canvases = new ArrayList<>();

        myParents.getOrDefault(aManifestID, Set.of()).forEach(uncheck(canvasID -> {
            final Row canvasRow = RowColumn.fromJSON(myCsvData.get(canvasID));
            final Canvas canvas = myBuilder.build(canvasRow, aMinter);
            final int canvasWidth = canvasRow.getMediaWidth().orElse(0);
            final int canvasHeight = canvasRow.getMediaHeight().orElse(0);
            final String target = canvasRow.getTarget().orElse(null);
            final AtomicInteger width = new AtomicInteger(canvasWidth);
            final AtomicInteger height = new AtomicInteger(canvasHeight);
            final Set<String> children = myParents.get(canvasID);

            if (children == null || children.isEmpty()) {
                // If we don't have any children, we're probably dealing with a single image we can paint directly
                canvasRow.getFileName().ifPresent(uncheck(fileName -> {
                    final ImageContent imageContent = new ImageContent(myBuilder.getID(canvasID, IMAGE));
                    final ImageService imageService = new ImageService2(myBuilder.getID(canvasID, IMAGE_SERVICE_2));

                    imageContent.setServices(imageService);

                    if (target != null) {
                        canvas.paintWith(target, imageContent);
                    } else {
                        canvas.paintWith(imageContent);
                    }
                }));
            } else {
                final List<ContentResource<?>> choiceResources = new ArrayList<>();
                final List<ContentResource<?>> layerResources = new ArrayList<>();

                children.forEach(uncheck(paintedID -> {
                    final Row paintedRow = RowColumn.fromJSON(myCsvData.get(paintedID));
                    final int paintedWidth = paintedRow.getMediaWidth().orElse(0);
                    final int paintedHeight = paintedRow.getMediaHeight().orElse(0);

                    width.updateAndGet(w -> (canvasWidth == 0 && paintedWidth > w) ? paintedWidth : w);
                    height.updateAndGet(h -> (canvasHeight == 0 && paintedHeight > h) ? paintedHeight : h);

                    paintedRow.getObjectType().ifPresent(uncheck(objectType -> {
                        switch (objectType) {
                            case Keys.CHOICE -> choiceResources.add(myBuilder.build(paintedRow, aMinter));
                            case Keys.LAYER -> layerResources.add(myBuilder.build(paintedRow, aMinter));
                            default -> throw new MappingException();
                        }
                    }));
                }));

                if (!choiceResources.isEmpty()) {
                    if (target != null) {
                        canvas.paintWith(target, true, choiceResources);
                    } else {
                        canvas.paintWith(true, choiceResources);
                    }
                }

                layerResources.forEach(layerResource -> {
                    if (target != null) {
                        canvas.paintWith(target, false, layerResource);
                    } else {
                        canvas.paintWith(false, layerResource);
                    }
                });
            }

            // Only set width and height if the canvas doesn't have pre-existing dimensions
            if (canvasWidth == 0 && canvasHeight == 0 && width.get() > 0 && height.get() > 0) {
                canvas.setWidthHeight(width.get(), height.get());
            }

            canvases.add(canvas);
        }));

        return canvases;
    }

    /**
     * Closes the database.
     *
     * @throws IOException If there is trouble closing the database
     */
    @SuppressWarnings({ PMD.USE_TRY_WITH_RESOURCES })
    public void close() throws IOException {
        try {
            myZipWriter.close();
        } finally {
            // Deletes the output file if empty and logs warning
            if (myZipWriter.getEntryCount() == 0) {
                if (!myOutputFile.toFile().delete()) {
                    LOGGER.warn(MessageCodes.JPA_184, myOutputFile);
                }

                LOGGER.warn(MessageCodes.JPA_183);
            }

            if (!myDatabase.isClosed()) {
                myDatabase.close();
            }

            // The database file is deleted when it's closed, which leaves its directory empty
            Files.deleteIfExists(myDatabaseDir);
        }
    }

    /**
     * Gets the database file. This is used in testing.
     *
     * @return The path of the database file
     */
    Path getDatabaseFile() {
        return myDatabaseDir.resolve(DB_FILE_NAME);
    }

    /**
     * Retrieves a random canvas from a given list of canvases. If the list is empty or no valid index can be generated,
     * the method will return an empty {@code Optional}.
     *
     * @param aCanvases the list of canvases from which a random canvas will be selected
     * @return an {@code Optional} containing a randomly selected {@code Canvas}, or an empty {@code Optional} if the
     *         list is empty or no valid index is available
     */
    private Optional<Canvas> getRandomCanvas(final List<Canvas> aCanvases) {
        final int index = getRandomIndex(aCanvases.size());
        return index >= 0 ? Optional.of(aCanvases.get(index)) : Optional.empty();
    }

    /**
     * Gets a random index from 0 to a given size. We use a padded start (i.e., THUMBNAIL_COUNT) to skip the first few
     * thumbnails because often the first few are the least interesting. If the padding is greater than the number of
     * thumbnails, though, we use zero as the start.
     *
     * @param aSize The maximum size of the range to generate an index from
     * @return A random index from 0 to a given size
     */
    private int getRandomIndex(final int aSize) {
        return aSize > THUMBNAIL_COUNT ? myIndexGenerator.nextInt(THUMBNAIL_COUNT, aSize)
                : aSize > 0 ? myIndexGenerator.nextInt(0, aSize) : -1;
    }

    /**
     * Creates a database for the CSV data.
     *
     * @param aDbFile The file to keep the database in, which is deleted when the database is closed
     * @return A database for the CSV data
     */
    private DB createDatabase(final Path aDbFile) {
        final long allocationSize = 64 * 1024 * 1024; // Was 256 * 1024 * 1024 before
        final DBMaker.Maker maker = DBMaker.fileDB(aDbFile.toFile());

        // We don't use cleanerHackEnable() because it accesses Unsafe Java code and newer JDKs warn about it
        maker.fileMmapEnableIfSupported().fileMmapPreclearDisable().fileDeleteAfterClose();
        return maker.closeOnJvmShutdown().allocateIncrement(allocationSize).make();
    }
}
