
package info.freelibrary.iiif.presentation.v3;

import info.freelibrary.iiif.presentation.v3.id.UriUtils;

/**
 * A link from a range to an {@link AnnotationCollection} that contains or references supplementing annotations.
 */
public class SupplementaryAnnotations {

    /**
     * The supplementary annotation's ID.
     */
    private String myID;

    /**
     * Creates a link to an {@link AnnotationCollection} that contains supplementary annotations.
     *
     * @param aID An ID of an annotation collection
     */
    public SupplementaryAnnotations(final String aID) {
        myID = UriUtils.checkID(aID, true);
    }

    /**
     * Creates a new {@link SupplementaryAnnotations} that contains supplementary annotations from the supplied.
     *
     * @param aCollection A collection of supplementary annotations
     */
    public SupplementaryAnnotations(final SupplementaryAnnotations aCollection) {
        myID = aCollection.getID();
    }

    /**
     * Creates a copy of this {@link SupplementaryAnnotations}.
     *
     * @return A copy of this {@link SupplementaryAnnotations}
     */
    public SupplementaryAnnotations copy() {
        return new SupplementaryAnnotations(this);
    }

    /**
     * Gets the ID of the linked annotation collection.
     *
     * @return The ID of the linked annotation collection
     */
    public String getID() {
        return myID;
    }

    /**
     * Gets the type of the supplementary annotations.
     *
     * @return The supplementary annotations type
     */
    public String getType() {
        return ResourceTypes.ANNOTATION_COLLECTION;
    }

    /**
     * Sets the ID of the linked annotation collection.
     *
     * @param aID The ID of the linked annotation collection
     * @return The supplementary annotations
     */
    public SupplementaryAnnotations setID(final String aID) {
        myID = UriUtils.checkID(aID, true);
        return this;
    }

}
