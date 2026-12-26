package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Warns about the properties and values of services that aren't modeled, which reading drops. Each class and property
 * (or value) is warned about only the first time it's seen, so a large manifest doesn't flood the log.
 */
final class UnsupportedProperties {

    /** The logger for unsupported properties. */
    private static final Logger LOGGER = LoggerFactory.getLogger(UnsupportedProperties.class, MessageCodes.BUNDLE);

    /** The separator between the parts of a key in the set of warnings already logged. */
    private static final char SEPARATOR = '|';

    /** The warnings already logged, as class, property and (for a value) value. */
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    /**
     * Prevents instantiation of this utility class.
     */
    private UnsupportedProperties() {
        // This is intentionally left empty
    }

    /**
     * Warns about each of an object's properties that isn't one of the supported ones.
     *
     * @param aNode A JSON object
     * @param aOwner The class the object is read into
     * @param aSupported The names of the properties the class supports
     */
    static void check(final JsonTree aNode, final Class<?> aOwner, final Set<String> aSupported) {
        check(aNode, aOwner, aSupported, "");
    }

    /**
     * Warns about each of an object's properties that isn't one of the supported ones.
     *
     * @param aNode A JSON object
     * @param aOwner The class the object is read into
     * @param aSupported The names of the properties the class supports
     * @param aPrefix A prefix for the names in the warnings, such as {@code "profile."} for a nested object
     */
    static void check(final JsonTree aNode, final Class<?> aOwner, final Set<String> aSupported,
            final String aPrefix) {
        final Iterator<Map.Entry<String, JsonTree>> fields = aNode.fields();

        while (fields.hasNext()) {
            final String name = fields.next().getKey();

            if (!aSupported.contains(name)) {
                property(aOwner, aPrefix + name);
            }
        }
    }

    /**
     * Warns about a property that isn't supported.
     *
     * @param aOwner The class the property was read for
     * @param aName The property's name
     */
    static void property(final Class<?> aOwner, final String aName) {
        final String owner = aOwner.getSimpleName();

        if (WARNED.add(owner + SEPARATOR + aName)) {
            LOGGER.warn(MessageCodes.JPA_208, aName, owner);
        }
    }

    /**
     * Warns about a value of a property that isn't supported, such as a feature name that isn't known.
     *
     * @param aOwner The class the value was read for
     * @param aName The property's name
     * @param aValue The value
     */
    static void value(final Class<?> aOwner, final String aName, final String aValue) {
        final String owner = aOwner.getSimpleName();

        if (WARNED.add(owner + SEPARATOR + aName + SEPARATOR + aValue)) {
            LOGGER.warn(MessageCodes.JPA_209, aValue, aName, owner);
        }
    }
}
