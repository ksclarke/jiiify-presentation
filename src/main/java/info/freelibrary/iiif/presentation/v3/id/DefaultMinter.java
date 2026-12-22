
package info.freelibrary.iiif.presentation.v3.id;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.CanvasResource;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.annotation.AbstractCanvasAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.StringUtils;
import info.freelibrary.util.warnings.PMD;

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

    /** What an annotation body is called in messages, since it doesn't have a class of its own. */
    private static final String BODY_TYPE = "annotation body";

    /** A template for supplying canvas IDs. */
    private static final String CANVAS_ID_TEMPLATE = "{}/canvas-{}";

    /**
     * All the alpha-numeric characters we use in creating NOIDs; lower case L is not used because it looks like "1".
     */
    private static final char[] CHARS = { 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'm', 'n', 'o',
        'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z', '1', '2', '3', '4', '5', '6', '7', '8', '9', '0' };

    /** The characters we use in creating NOIDs, as a string, for checking whether a character is one of them. */
    private static final String NOID_CHARS = new String(CHARS);

    /** The character that comes before the NOID in every ID template. */
    private static final char NOID_SEPARATOR = '-';

    /** The default minter's logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultMinter.class, MessageCodes.BUNDLE);

    /** The number of characters in a NOID. */
    private static final int NOID_LENGTH = 4;

    /** The maximum number of NOIDs, given the size of our character array and the NOID length: 35 to the 4th. */
    private static final int MAX_NOID_COUNT = 1_500_625;

    /** The LCG's modulus: the smallest power of two that's at least {@link #MAX_NOID_COUNT} (2,097,152). */
    private static final long LCG_MODULUS = 1L << 21;

    /** A mask that takes a number modulo {@link #LCG_MODULUS}. */
    private static final long LCG_MASK = LCG_MODULUS - 1;

    /** The LCG's multiplier, from Numerical Recipes; it's one more than a multiple of four, as a full cycle needs. */
    private static final long LCG_MULTIPLIER = 1_664_525L;

    /** A template for supplying page IDs. */
    private static final String PAGE_ID_TEMPLATE = "{}/anno-page-{}";

    /** A template for supplying body IDs. */
    private static final String BODY_ID_TEMPLATE = "{}/body-{}";

    /** A template for supplying range IDs. */
    private static final String RANGE_ID_TEMPLATE = "{}/range-{}";

    /**
     * The NOIDs this minter mustn't use: the ones it has minted, and the ones at the end of IDs the manifest already
     * uses. Keeping NOIDs rather than whole IDs means each NOID is used once in a manifest, whatever the ID's template,
     * so the minter always knows how many it has left.
     */
    private final Set<String> myUsedNoids = new HashSet<>();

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

        // Record which NOIDs are already in use by this manifest
        addUsedNoids(findManifestIDs(aManifest));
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
            return mint(ANNO_ID_TEMPLATE, myManifestID);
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
            return mint(PAGE_ID_TEMPLATE, aCanvasResource.getID());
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
            return mint(CANVAS_ID_TEMPLATE, myManifestID);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID, Canvas.class.getSimpleName());
        }
    }

    /**
     * Generates a unique annotation body ID based on the supplied annotation ID. It throws a MintingException if the
     * ID generation process encounters an issue.
     *
     * @param anAnnotationID The annotation ID used as a base for generating the annotation body ID
     * @return A unique annotation body ID
     * @throws MintingException If the ID generation process encounters an issue
     */
    @Override
    public synchronized String getAnnotationBodyID(final String anAnnotationID) {
        try {
            return mint(BODY_ID_TEMPLATE, anAnnotationID);
        } catch (final NoSuchElementException details) {
            throw new MintingException(details, MessageCodes.JPA_105, myManifestID, BODY_TYPE);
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
            return mint(RANGE_ID_TEMPLATE, myManifestID);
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
        return MAX_NOID_COUNT - myUsedNoids.size();
    }

    /**
     * Gets total number of IDs that this minter can mint.
     *
     * @return The number of IDs that this minter can mint
     */
    @Override
    public int size() {
        return MAX_NOID_COUNT;
    }

    /**
     * Records the NOIDs at the end of the IDs the supplied manifest already uses, so this minter won't use them. This
     * doesn't look at all IDs, just the ones a minter might create. The manifest is checked on its own first, so a
     * duplicate within the manifest is still reported, while NOIDs this minter already knows are skipped.
     *
     * @param aManifest A manifest whose IDs this minter should avoid
     * @throws MintingException If the manifest uses the same canvas ID more than once
     */
    @Override
    public synchronized void addExistingIDs(final Manifest aManifest) {
        addUsedNoids(findManifestIDs(aManifest));
    }

    /**
     * Gets the IDs from annotations, and from their bodies when they have one. Annotations may share a body, so a
     * repeated body ID isn't reported.
     *
     * @param <A> A type of annotation
     * @param aAnnotationList A list of annotations
     * @param aIDs The IDs found so far in the manifest, to which these are added
     */
    private static <A extends AbstractCanvasAnnotation<A>> void findAnnotationIDs(final List<A> aAnnotationList,
            final Set<String> aIDs) {
        aAnnotationList.forEach(annotation -> {
            if (!aIDs.add(annotation.getID())) {
                LOGGER.warn(MessageCodes.JPA_100, annotation.getID());
            }

            annotation.getBodyID().ifPresent(aIDs::add);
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
     * Gets the NOID at the supplied position: the position written in base 35, using our characters as its digits.
     *
     * @param aIndex A position, from zero to one less than {@link #MAX_NOID_COUNT}
     * @return The NOID at that position
     */
    private static String getNoid(final int aIndex) {
        final char[] noid = new char[NOID_LENGTH];

        int remainder = aIndex;

        for (int position = NOID_LENGTH - 1; position >= 0; position--) {
            noid[position] = CHARS[remainder % CHARS.length];
            remainder /= CHARS.length;
        }

        return new String(noid);
    }

    /**
     * Records the NOIDs at the end of the supplied IDs as used. An ID that doesn't end with something that could be
     * one of our NOIDs is ignored, since this minter could never mint it.
     *
     * @param aIDs IDs a manifest already uses
     */
    private void addUsedNoids(final Set<String> aIDs) {
        for (final String id : aIDs) {
            if (id != null) {
                final String noid = id.substring(id.lastIndexOf(NOID_SEPARATOR) + 1);

                if (noid.length() == NOID_LENGTH && noid.chars().allMatch(ch -> NOID_CHARS.indexOf(ch) != -1)) {
                    myUsedNoids.add(noid);
                }
            }
        }
    }

    /**
     * Mints an ID from the supplied template and base, using a NOID that hasn't been used yet.
     *
     * @param aTemplate An ID template
     * @param aBase The ID that goes in front of the NOID
     * @return A new ID
     * @throws NoSuchElementException If the minter has run out of NOIDs
     */
    private String mint(final String aTemplate, final String aBase) {
        return StringUtils.format(aTemplate, aBase, myIterator.next());
    }

    /**
     * An iterator that returns every unused NOID once, in a pseudo-random order, without building them all first. It
     * steps a linear congruential generator (LCG), whose modulus is the smallest power of two that's at least the
     * number of NOIDs, and skips the values that are too big to be a NOID's position. With an odd increment and a
     * multiplier one more than a multiple of four, the LCG reaches every value below its modulus once before it
     * repeats (the Hull-Dobell theorem), so the iterator gets to every NOID position once. It skips the NOIDs that are
     * already used, and marks the ones it returns as used. So every NOID it has passed is used, and while any NOID is
     * unused, the iterator still has one ahead of it.
     */
    private class NoidIterator implements Iterator<String> {

        /**
         * The LCG's increment; any odd one gives a full cycle, and each one gives a different order.
         */
        private final long myIncrement;

        /**
         * The LCG's latest value.
         */
        private long myIndex;

        /**
         * Creates a new NOID iterator with a random increment and starting point.
         */
        @SuppressWarnings({ "java:S2245" })
        NoidIterator() {
            final ThreadLocalRandom randomizer = ThreadLocalRandom.current();

            myIncrement = randomizer.nextLong(LCG_MODULUS / 2) * 2 + 1;
            myIndex = randomizer.nextLong(LCG_MODULUS);

            LOGGER.trace(MessageCodes.JPA_106, myManifestID, myIndex, myIncrement);
        }

        @Override
        public boolean hasNext() {
            return myUsedNoids.size() < MAX_NOID_COUNT;
        }

        @Override
        public String next() {
            if (hasNext()) {
                // One full LCG cycle is always enough to find an unused NOID; the limit just rules out an endless loop
                for (long step = 0; step < LCG_MODULUS; step++) {
                    myIndex = (LCG_MULTIPLIER * myIndex + myIncrement) & LCG_MASK;

                    final String noid = myIndex < MAX_NOID_COUNT ? getNoid((int) myIndex) : null;

                    if (noid != null && myUsedNoids.add(noid)) {
                        return noid;
                    }
                }
            }

            throw new NoSuchElementException();
        }

    }
}
