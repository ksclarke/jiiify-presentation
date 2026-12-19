
package info.freelibrary.iiif.presentation.v3.nativelib;

import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;

/**
 * The C entry points of the library's native shared library. For now, this is a stub that confirms the shared library
 * builds; what it exposes, for callers like Go, Python, or WASM, is still to be decided.
 */
public final class NativeLibrary {

    /** The version of the native library's C API. */
    public static final int API_VERSION = 1;

    /**
     * Creates a new native library class; it's not meant to be instantiated.
     */
    private NativeLibrary() {
        // This is intentionally left empty.
    }

    /**
     * Gets the version of the native library's C API, so callers can check which functions they can use.
     *
     * @param aThread The calling thread's isolate
     * @return The version of the C API
     */
    @CEntryPoint(name = "jiiify_api_version")
    public static int getApiVersion(final IsolateThread aThread) {
        return API_VERSION;
    }
}
