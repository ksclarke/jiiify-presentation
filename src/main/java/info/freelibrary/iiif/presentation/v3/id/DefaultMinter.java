
package info.freelibrary.iiif.presentation.v3.id;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.CanvasResource;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.I18nRuntimeException;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.Stopwatch;
import info.freelibrary.util.StringUtils;
import info.freelibrary.util.warnings.PMD;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mints intra-manifest IDs using predictable ID templates. A minter is shared by everything that gets one for the same
 * manifest from {@link MinterFactory}, so its methods are synchronized.
 */
class DefaultMinter implements Minter {

    /** A template for supplying annotation IDs. */
    private static final String ANNO_ID_TEMPLATE = "{}/annotations/anno-{}";

    /** A template for supplying canvas IDs. */
    private static final String CANVAS_ID_TEMPLATE = "{}/canvas-{}";

    /**
     * All the alpha-numeric characters we use in creating NOIDs; lower case L is not used because it looks like "1".
     */
    private static final char[] CHARS = { 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'm', 'n', 'o',
        'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z', '1', '2', '3', '4', '5', '6', '7', '8', '9', '0' };

    /** The default minter's logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultMinter.class, MessageCodes.BUNDLE);

    /** The maximum number of NOIDs, given the size of our character array. */
    private static final int MAX_NOID_COUNT = 1_500_625;

    /** The list of NOIDs. */
    private static final List<String> NOIDS; // Static array is initialized just once

    /** A template for supplying page IDs. */
    private static final String PAGE_ID_TEMPLATE = "{}/anno-page-{}";

    /** A template for supplying body IDs. */
    private static final String BODY_ID_TEMPLATE = "{}/body-{}";

    /** A template for supplying range IDs. */
    private static final String RANGE_ID_TEMPLATE = "{}/range-{}";

    // The static initialization of the NOID list.
    static {
        final Stopwatch stopwatch = new Stopwatch().start();
        final List<String> pairs = new ArrayList<>(CHARS.length * CHARS.length);
        final List<String> noids = new ArrayList<>(MAX_NOID_COUNT);

        // Create every two-character pair, then every NOID as one pair followed by another. An earlier version
        // computed each NOID's characters from a counter, and on Oracle GraalVM 25.0.4 on Apple Silicon, that loop
        // stopped early, at a different point on each run; the size check below catches anything like that
        for (final char first : CHARS) {
            for (final char second : CHARS) {
                pairs.add(String.valueOf(new char[] { first, second }));
            }
        }

        for (final String start : pairs) {
            for (final String end : pairs) {
                noids.add(start + end);
            }
        }

        // Shuffle them so they appear to be random
        Collections.shuffle(noids);

        // Finalize the NOIDs List for all future minters
        NOIDS = Collections.unmodifiableList(noids);
        LOGGER.debug(MessageCodes.JPA_101, stopwatch.stop().getSeconds());

        // Do a sanity check on the number of NOIDs in our list
        if (MAX_NOID_COUNT != NOIDS.size()) {
            throw new I18nRuntimeException(MessageCodes.BUNDLE, MessageCodes.JPA_102, NOIDS.size(), MAX_NOID_COUNT);
        }
    }

    /**
     * The IDs this minter mustn't mint: the ones the manifest already uses, and the ones this minter has minted.
     */
    private final Set<String> myExistingIDs = new HashSet<>();

    /**
     * A NOID iterator.
     */
    private final Iterator<String> myIterator;

    /**
     * A manifest ID.
     */
    private final String myManifestID;

    /**
     * Creates a manifest component ID minter.
     *
     * @param aManifest The manifest for which to mint IDs
     */
    DefaultMinter(final Manifest aManifest) {
        myManifestID = aManifest.getID();
        myIterator = new NoidIterator();

        // Record which IDs are already in use by this manifest
        myExistingIDs.addAll(findManifestIDs(aManifest));
    }

    /**
     * A minter that just takes a manifest ID. It won't know about IDs that already exist in a manifest.
     *
     * @param aManifestID A manifest ID
     */
    DefaultMinter(final String aManifestID) {
        myManifestID = aManifestID;
        myIterator = new NoidIterator();
    }

    /**
     * Gets a new annotation ID.
     *
     * @return An ID to use on an annotation
     */
    @Override
    public synchronized String getAnnotationID() {
        try {
            final String id = StringUtils.format(ANNO_ID_TEMPLATE, myManifestID, myIterator.next());
            return myExistingIDs.contains(id) ? getAnnotationID() : remember(id);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID, Annotation.class.getSimpleName());
        }
    }

    /**
     * Gets a new annotation page ID.
     *
     * @param <C> A type of canvas
     * @param aCanvasResource The canvas that the annotation page is going onto
     * @return An ID to use on the supplied annotation page
     */
    @Override
    public synchronized <C extends CanvasResource<C>> String getAnnotationPageID(
            final CanvasResource<C> aCanvasResource) {
        try {
            final String canvasID = aCanvasResource.getID();
            final String id = StringUtils.format(PAGE_ID_TEMPLATE, canvasID, myIterator.next());

            return myExistingIDs.contains(id) ? getAnnotationPageID(aCanvasResource) : remember(id);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID,
                    AnnotationPage.class.getSimpleName());
        }
    }

    /**
     * Gets a new canvas ID.
     *
     * @return An ID to use on a canvas
     */
    @Override
    public synchronized String getCanvasID() {
        try {
            final String id = StringUtils.format(CANVAS_ID_TEMPLATE, myManifestID, myIterator.next());
            return myExistingIDs.contains(id) ? getCanvasID() : remember(id);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID, Canvas.class.getSimpleName());
        }
    }

    /**
     * Generates a unique annotation body ID based on the supplied annotation ID. If the generated ID already exists,
     * the method recursively attempts to generate a new unique ID. It throws a MintingException if the ID generation
     * process encounters an issue.
     *
     * @param anAnnotationID The annotation ID used as a base for generating the annotation body ID
     * @return A unique annotation body ID
     * @throws MintingException If the ID generation process encounters an issue
     */
    @Override
    public synchronized String getAnnotationBodyID(final String anAnnotationID) {
        try {
            final String id = StringUtils.format(BODY_ID_TEMPLATE, anAnnotationID, myIterator.next());
            return myExistingIDs.contains(id) ? getAnnotationBodyID(anAnnotationID) : remember(id);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID, Canvas.class.getSimpleName());
        }
    }

    // Could also do an annotation ID that lives under an AnnotationPage

    /**
     * Gets the manifest ID associated with this minter.
     *
     * @return The manifest ID associated with this minter
     */
    @Override
    public String getManifestID() {
        return myManifestID;
    }

    /**
     * Gets a new range ID.
     *
     * @return An ID to use on a range
     */
    @Override
    public synchronized String getRangeID() {
        try {
            final String id = StringUtils.format(RANGE_ID_TEMPLATE, myManifestID, myIterator.next());
            return myExistingIDs.contains(id) ? getRangeID() : remember(id);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID, Range.class.getSimpleName());
        }
    }

    /**
     * Returns whether there is another ID available to be minted.
     *
     * @return Whether there is another ID available to be minted
     */
    @Override
    public synchronized boolean hasNext() {
        return myIterator.hasNext();
    }

    /**
     * Gets the number of IDs that are available for use.
     *
     * @return The number of IDs that are available for use
     */
    @Override
    public synchronized int remaining() {
        return NOIDS.size() - myExistingIDs.size();
    }

    /**
     * Gets total number of IDs that this minter can mint.
     *
     * @return The number of IDs that this minter can mint
     */
    @Override
    public int size() {
        return NOIDS.size();
    }

    /**
     * Records the IDs the supplied manifest already uses, so this minter won't mint them. This doesn't look for all
     * IDs, just the ones a minter might create. The manifest is checked on its own first, so a duplicate within the
     * manifest is still reported, while IDs this minter already knows are skipped.
     *
     * @param aManifest A manifest whose IDs this minter should avoid
     * @throws MintingException If the manifest uses the same canvas ID more than once
     */
    @Override
    public synchronized void addExistingIDs(final Manifest aManifest) {
        myExistingIDs.addAll(findManifestIDs(aManifest));
    }

    /**
     * Gets the IDs from annotations.
     *
     * @param <A> A type of annotation
     * @param aAnnotationList A list of annotations
     * @param aIDs The IDs found so far in the manifest, to which these are added
     */
    private static <A extends Annotation<A>> void findAnnotationIDs(final List<A> aAnnotationList,
            final Set<String> aIDs) {
        aAnnotationList.forEach(annotation -> {
            if (!aIDs.add(annotation.getID())) {
                LOGGER.warn(MessageCodes.JPA_100, annotation.getID());
            }
        });
    }

    /**
     * Finds the IDs a manifest uses. This doesn't look for all IDs, but just the ones that a minter might create.
     *
     * @param aManifest A supplied manifest
     * @return The IDs the manifest uses
     * @throws MintingException If the manifest uses the same canvas ID more than once
     */
    @SuppressWarnings({ PMD.COGNITIVE_COMPLEXITY })
    private static Set<String> findManifestIDs(final Manifest aManifest) {
        final Set<String> ids = new HashSet<>();

        for (final Canvas canvas : aManifest.getCanvases()) {
            if (!ids.add(canvas.getID())) {
                throw new MintingException(MessageCodes.JPA_100, canvas.getID());
            }

            for (final AnnotationPage<PaintingAnnotation> paintingPage : canvas.getPaintingPages()) {
                if (!ids.add(paintingPage.getID())) {
                    LOGGER.warn(MessageCodes.JPA_100, paintingPage.getID());
                }

                findAnnotationIDs(paintingPage.getAnnotations(), ids);
            }

            for (final AnnotationPage<SupplementingAnnotation> supplementingPage : canvas.getSupplementingPages()) {
                if (!ids.add(supplementingPage.getID())) {
                    LOGGER.warn(MessageCodes.JPA_100, supplementingPage.getID());
                }

                findAnnotationIDs(supplementingPage.getAnnotations(), ids);
            }
        }

        aManifest.getRanges().forEach(range -> {
            if (!ids.add(range.getID())) {
                LOGGER.warn(MessageCodes.JPA_100, range.getID());
            }
        });

        return ids;
    }

    /**
     * Records an ID this minter is about to return, so it's never minted again.
     *
     * @param aID An ID to be used
     * @return The ID to be used
     */
    private String remember(final String aID) {
        myExistingIDs.add(aID);
        return aID;
    }

    /**
     * An iterator that returns NOIDs in a pseudo-random order.
     */
    private class NoidIterator implements Iterator<String> {

        /**
         * The high end of an integer range used for randomization.
         */
        private static final int MAX_RANDOM_INT = 20;

        /**
         * The number of NOIDs this iterator has returned.
         */
        private int myCount;

        /**
         * The index position for the next available NOID.
         */
        private int myIndex;

        /**
         * The number of times we've cycled through the array.
         */
        private int myIteration;

        /**
         * The number of NOIDs to skip in each iteration.
         */
        private int mySkipCount;

        /**
         * Where the iterator started cycling through the array.
         */
        private final int myStart;

        /**
         * Creates a new NOID iterator with a randomized start and skip count.
         */
        @SuppressWarnings({ "java:S2245" })
        NoidIterator() {
            final ThreadLocalRandom randomizer = ThreadLocalRandom.current();

            // The MAX_RANDOM_INT + 1 makes the int range inclusive
            myStart = randomizer.nextInt(0, MAX_RANDOM_INT + 1);
            mySkipCount = randomizer.nextInt(1, MAX_RANDOM_INT + 1);
            myIndex = myStart;

            LOGGER.trace(MessageCodes.JPA_106, myManifestID, myStart, mySkipCount);
        }

        @Override
        public boolean hasNext() {
            return myCount < MAX_NOID_COUNT;
        }

        @Override
        @SuppressWarnings(PMD.AVOID_DEEPLY_NESTED_IF_STMTS)
        public String next() {
            final String noid;

            if (!hasNext()) {
                throw new NoSuchElementException(new IndexOutOfBoundsException(myIndex));
            }

            noid = NOIDS.get(myIndex);

            // Check to see if we've retrieved all the possible NOIDs and increment if not
            if (++myCount < MAX_NOID_COUNT) {
                myIndex += mySkipCount;

                // When at the end of an iteration cycle, reset the index to a new start
                if (myIndex >= MAX_NOID_COUNT) {
                    myIndex = ++myIteration + myStart;

                    // Loop around to get the remaining ones from the start of the array
                    if (myIndex >= mySkipCount + myStart) {
                        mySkipCount = 1;
                        myIndex = 0;
                    }
                }
            }

            return noid;
        }

    }
}
