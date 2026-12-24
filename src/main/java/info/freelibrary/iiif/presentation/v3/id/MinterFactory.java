
package info.freelibrary.iiif.presentation.v3.id;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import info.freelibrary.iiif.presentation.v3.Manifest;

/**
 * A factory that returns the minter used in automatically creating IDs for resources related to a manifest.
 *
 * <p>
 * The factory's minters create IDs that end with short NOIDs, like <code>{manifest-id}/canvas-x7k2</code>. To create
 * IDs some other way, implement {@link Minter} and pass an instance of it to the constructors that take a minter, like
 * {@link info.freelibrary.iiif.presentation.v3.Canvas#Canvas(Minter) Canvas(Minter)}, instead of getting one here.
 * </p>
 */
public final class MinterFactory {

    /** The minters, by manifest ID; a manifest keeps the same minter, so it never gets an ID twice. */
    private static final Map<String, Minter> MINTERS = new ConcurrentHashMap<>();

    /**
     * Private constructor for the factory.
     */
    private MinterFactory() {
        // This is intentionally empty
    }

    /**
     * Gets a minter for the supplied manifest. The first call for a manifest ID creates the minter, which records the
     * IDs the manifest already uses; later calls for the same manifest ID, through either <code>getMinter</code>
     * method, return that same minter. When this method returns a minter that already existed, it first passes the
     * manifest to {@link Minter#addExistingIDs(Manifest)}, so the minter learns about IDs added to the manifest since.
     *
     * @param aManifest The manifest associated with the minter
     * @return The minter associated with the manifest
     * @throws MintingException If the manifest uses the same canvas ID more than once
     */
    public static Minter getMinter(final Manifest aManifest) {
        final boolean[] created = { false };
        final Minter minter = MINTERS.computeIfAbsent(aManifest.getID(), id -> {
            created[0] = true;
            return new DefaultMinter(aManifest);
        });

        // A new minter has just read the manifest; one that already existed may have missed IDs added since
        if (!created[0]) {
            minter.addExistingIDs(aManifest);
        }

        return minter;
    }

    /**
     * Gets a minter for the supplied manifest ID. The first call for a manifest ID creates the minter; later calls for
     * the same manifest ID, through either <code>getMinter</code> method, return that same minter.
     *
     * @param aManifestID The ID of a manifest associated with the minter
     * @return The minter associated with the supplied manifest ID
     */
    public static Minter getMinter(final String aManifestID) {
        return MINTERS.computeIfAbsent(aManifestID, DefaultMinter::new);
    }
}
