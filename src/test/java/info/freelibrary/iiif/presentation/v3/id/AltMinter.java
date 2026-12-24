
package info.freelibrary.iiif.presentation.v3.id;

import info.freelibrary.iiif.presentation.v3.CanvasResource;

/**
 * A minter of a user's own, for testing that one can be passed to the constructors that take a minter.
 */
public final class AltMinter implements Minter {

    /** The test manifest ID. */
    private final String myManifestID;

    /**
     * Creates an alternate minter.
     *
     * @param aID A manifest ID to use with the AltMinter.
     */
    AltMinter(final String aID) {
        myManifestID = aID;
    }

    @Override
    public String getAnnotationID() {
        return AltMinter.class.getSimpleName();
    }

    @Override
    public <C extends CanvasResource<C>> String getAnnotationPageID(final CanvasResource<C> aCanvasResource) {
        return AltMinter.class.getSimpleName();
    }

    @Override
    public String getAnnotationBodyID(final String aAnnotationID) {
        return AltMinter.class.getSimpleName();
    }

    @Override
    public String getCanvasID() {
        return AltMinter.class.getSimpleName();
    }

    @Override
    public String getManifestID() {
        return myManifestID;
    }

    @Override
    public String getRangeID() {
        return AltMinter.class.getSimpleName();
    }

    @Override
    public boolean hasNext() {
        return true;
    }

    @Override
    public int remaining() {
        return Integer.MAX_VALUE;
    }

    @Override
    public int size() {
        return Integer.MAX_VALUE;
    }
}
