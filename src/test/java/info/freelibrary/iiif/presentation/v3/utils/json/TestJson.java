package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.Map;

/**
 * A test-only JSON utility that parses JSON into the same {@link JsonTree} the adapters use.
 */
final class TestJson {

    /**
     * Prevents instantiation of this utility class.
     */
    private TestJson() {
        // This intentionally left empty
    }

    /**
     * Parses the supplied JSON string into a tree.
     *
     * @param aJson A JSON string
     * @return The parsed tree
     */
    static JsonTree readTree(final String aJson) {
        return JsonTrees.parse(aJson);
    }

    /**
     * Returns the fields of an object node, so they can be looped over.
     *
     * @param aNode A node
     * @return The node's fields, in order; none if it isn't an object
     */
    static Iterable<Map.Entry<String, JsonTree>> properties(final JsonTree aNode) {
        return aNode::fields;
    }
}
