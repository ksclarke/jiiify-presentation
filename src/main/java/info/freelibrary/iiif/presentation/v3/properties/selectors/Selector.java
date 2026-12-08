
package info.freelibrary.iiif.presentation.v3.properties.selectors;

/**
 * A selector that can select a particular portion of a resource.
 */

@FunctionalInterface
public interface Selector {

    /**
     * Gets the type of selector.
     *
     * @return The selector type
     */
    default String getType() {
        // Gets the implementation class name since that's how we create selectors
        return getClass().getSimpleName();
    }

    /**
     * Sets the selector type.
     *
     * @param aType A selector type
     * @return The selector
     */
    default Selector setType(final String aType) {
        return this;
    }

    /**
     * Creates a copy of the selector.
     *
     * @return A copy of the selector
     */
    Selector copy();

}
