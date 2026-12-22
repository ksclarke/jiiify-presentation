
package info.freelibrary.iiif.presentation.v3.id;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.warnings.PMD;

/**
 * A factory that returns a minter used in automatically creating IDs for resources related to a manifest.
 */
public final class MinterFactory {

    /** The environmental property for the minter name. */
    public static final String ENV_MINTER_NAME = "JP_NOID_MINTER";

    /** The minter name property. */
    public static final String MINTER_NAME_PROPERTY = "jp.noid.minter";

    /** The default minter class' name. */
    private static final String DEFAULT_MINTER_NAME = DefaultMinter.class.getName();

    /** We keep an internal modifiable environmental map so we can modify it during testing. */
    private static final Map<String, String> ENV_PROPERTIES;

    /** The minters, by manifest ID; a manifest keeps the same minter, so it never gets an ID twice. */
    private static final Map<String, Minter> MINTERS = new ConcurrentHashMap<>();

    // The static map initializations.
    static {
        ENV_PROPERTIES = new HashMap<>(); // MinterFactory map is modifiable
        ENV_PROPERTIES.putAll(System.getenv()); // System map is not modifiable
    }

    /**
     * Private constructor for the factory.
     */
    private MinterFactory() {
        // This is intentionally empty
    }

    /**
     * Allows removing a particular minter implementation that has been set.
     *
     * @return The class name of the previously set minter implementation
     */
    public static String clearMinter() {
        return ENV_PROPERTIES.remove(ENV_MINTER_NAME);
    }

    /**
     * Gets a minter for the supplied manifest. The first call for a manifest ID creates the minter, which records the
     * IDs the manifest already uses; later calls for the same manifest ID, through either <code>getMinter</code>
     * method, return that same minter. When this method returns a minter that already existed, it first passes the
     * manifest to {@link Minter#addExistingIDs(Manifest)}, so the minter learns about IDs added to the manifest since.
     *
     * @param aManifest The manifest associated with the minter
     * @return The minter associated with the manifest
     * @throws MintingException If the minter can't be created, or the manifest uses the same canvas ID more than once
     */
    public static Minter getMinter(final Manifest aManifest) {
        final boolean[] created = { false };
        final Minter minter = MINTERS.computeIfAbsent(aManifest.getID(), id -> {
            created[0] = true;
            return createMinter(Manifest.class, aManifest);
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
     * @throws MintingException If the minter can't be created
     */
    public static Minter getMinter(final String aManifestID) {
        return MINTERS.computeIfAbsent(aManifestID, id -> createMinter(String.class, aManifestID));
    }

    /**
     * Allows setting a particular minter implementation that should be used.
     *
     * @param aClass A minter implementation class
     */
    public static void setMinter(final Class<?> aClass) {
        ENV_PROPERTIES.put(ENV_MINTER_NAME, aClass.getName());
    }

    /**
     * Gets the name of the minter implementation.
     *
     * @return The name of the minter implementation
     */
    private static String getMinterName() {
        final String minterName = ENV_PROPERTIES.get(ENV_MINTER_NAME);

        if (minterName == null) {
            return System.getProperty(MINTER_NAME_PROPERTY, DEFAULT_MINTER_NAME);
        }

        return minterName;
    }

    /**
     * Creates a minter of the configured class, using its constructor that takes the supplied argument.
     *
     * @param <T> The type of the constructor's argument
     * @param aType The class of the constructor's argument: {@link Manifest} or {@link String}
     * @param aArgument The manifest, or manifest ID, that the minter is for
     * @return A new minter for manifest component IDs
     * @throws MintingException If the minter can't be created
     */
    @SuppressWarnings(PMD.PRESERVE_STACK_TRACE) // A constructor's exception is rethrown whole, with its own trace
    private static <T> Minter createMinter(final Class<T> aType, final T aArgument) {
        try {
            final Class<?> clath = Class.forName(getMinterName());
            return (Minter) clath.getDeclaredConstructor(aType).newInstance(aArgument);
        } catch (final InvocationTargetException details) {
            // The minter's constructor threw: pass on its exception, rather than the reflection wrapper around it
            if (details.getCause() instanceof final RuntimeException cause) {
                throw cause;
            }

            throw new MintingException(details.getCause(), MessageCodes.JPA_107, details.getCause());
        } catch (IllegalAccessException | ClassNotFoundException | InstantiationException |
                NoSuchMethodException details) {
            throw new MintingException(details, MessageCodes.JPA_107, details.getMessage());
        }
    }
}
