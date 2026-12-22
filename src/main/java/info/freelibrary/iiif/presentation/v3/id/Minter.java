
package info.freelibrary.iiif.presentation.v3.id;

import info.freelibrary.iiif.presentation.v3.CanvasResource;
import info.freelibrary.iiif.presentation.v3.Manifest;

/**
 * An ID minter for manifests.
 */
public interface Minter {

    /**
     * Gets a new annotation ID.
     *
     * @return A new annotation ID
     */
    String getAnnotationID();

    /**
     * Gets a new annotation body ID.
     *
     * @param anAnnotationID An annotation ID
     * @return A new annotation body ID
     */
    String getAnnotationBodyID(String anAnnotationID);

    /**
     * Gets a new annotation page ID from the supplied canvas.
     *
     * @param <C> A type of canvas resource (e.g. Canvas, AccompanyingCanvas, PlaceholderCanvas, etc.)
     * @param aCanvasResource A canvas resource
     * @return A new annotation page ID
     */
    <C extends CanvasResource<C>> String getAnnotationPageID(CanvasResource<C> aCanvasResource);

    /**
     * Gets a new canvas ID.
     *
     * @return A new canvas ID
     */
    String getCanvasID();

    /**
     * Gets this minter's manifest ID.
     *
     * @return The manifest ID associated with this minter
     */
    String getManifestID();

    /**
     * Gets a new range ID.
     *
     * @return A new range ID
     */
    String getRangeID();

    /**
     * Whether the minter has another ID available.
     *
     * @return True if there is another ID available
     */
    boolean hasNext();

    /**
     * Gets the number of IDs that are available for use.
     *
     * @return The number of IDs that are available for use
     */
    int remaining();

    /**
     * Gets total number of IDs that this minter can mint.
     *
     * @return The total number of IDs that this minter can mint
     */
    int size();

    /**
     * Records the IDs that the supplied manifest already uses, so this minter won't mint them. IDs it already knows
     * are skipped, so calling this more than once with the same manifest is harmless. {@link MinterFactory} calls it
     * whenever a minter is requested for a manifest, so a minter that's reused also learns about IDs that were added to
     * the manifest after the minter was created.
     *
     * <p>
     * This default does nothing, which suits a minter that doesn't track the IDs a manifest uses. A minter that does
     * should override it.
     * </p>
     *
     * @param aManifest A manifest whose IDs this minter should avoid
     * @throws MintingException If the manifest itself uses the same canvas ID more than once
     */
    default void addExistingIDs(final Manifest aManifest) {
        // This is intentionally left empty
    }
}
