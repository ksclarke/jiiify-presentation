package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;

import io.avaje.json.JsonDataException;

/**
 * The position of a {@link TreeReader} in a {@link JsonTree}: the value it is at, and the objects and arrays it is
 * inside.
 */
final class TreeCursor {

    /** The location reported in error messages. */
    static final String LOCATION = "tree";

    /** The marker for a value that has been consumed. */
    private static final JsonTree CONSUMED = JsonTree.missing();

    /** The marker for no field name read ahead. */
    private static final Map.Entry<String, JsonTree> NO_FIELD = Map.entry("", CONSUMED);

    /** The open objects and arrays, innermost first. */
    private final Deque<Frame> myFrames = new ArrayDeque<>();

    /** The value the cursor is at, or {@link #CONSUMED} when it has been read. */
    private JsonTree myCurrent;

    /** The field whose name was read ahead by {@link #hasNextField()}, or {@link #NO_FIELD}. */
    private Map.Entry<String, JsonTree> myPendingField = NO_FIELD;

    /**
     * Creates a cursor at the root of a tree.
     *
     * @param aRoot A JSON tree
     */
    TreeCursor(final JsonTree aRoot) {
        myCurrent = aRoot;
    }

    /**
     * Returns the value the cursor is at, without moving past it.
     *
     * @return The current value
     * @throws JsonDataException If the cursor isn't at a value
     */
    JsonTree peek() {
        if (myCurrent == CONSUMED) {
            throw new JsonDataException("No value to read at " + LOCATION);
        }

        return myCurrent;
    }

    /**
     * Returns the value the cursor is at, and moves past it.
     *
     * @return The current value
     * @throws JsonDataException If the cursor isn't at a value
     */
    JsonTree take() {
        final JsonTree tree = peek();

        myCurrent = CONSUMED;

        return tree;
    }

    /**
     * Returns the value the cursor is at, checking its kind, and moves past it.
     *
     * @param aKind The expected kind
     * @return The current value
     * @throws JsonDataException If the cursor isn't at a value of that kind
     */
    JsonTree take(final JsonTree.Kind aKind) {
        final JsonTree tree = peek();

        if (tree.kind() != aKind) {
            throw new JsonDataException("Expected " + aKind + " but found " + tree.kind() + " at " + LOCATION);
        }

        myCurrent = CONSUMED;

        return tree;
    }

    /**
     * Enters the object or array the cursor is at.
     *
     * @param aKind The expected kind, object or array
     */
    void open(final JsonTree.Kind aKind) {
        myFrames.push(new Frame(take(aKind)));
    }

    /**
     * Leaves the innermost object or array.
     */
    void close() {
        myFrames.pop();
        myCurrent = CONSUMED;
        myPendingField = NO_FIELD;
    }

    /**
     * Leaves every object and array.
     */
    void clear() {
        myFrames.clear();
        myCurrent = CONSUMED;
        myPendingField = NO_FIELD;
    }

    /**
     * Moves to the next element of the innermost array, if there is one.
     *
     * @return True if the cursor is at an element
     */
    boolean hasNextElement() {
        if (myCurrent == CONSUMED) {
            myCurrent = frame().nextElement();
        }

        return myCurrent != CONSUMED;
    }

    /**
     * Reads the next field of the innermost object ahead, if there is one.
     *
     * @return True if there is another field
     */
    boolean hasNextField() {
        if (myPendingField == NO_FIELD) {
            myPendingField = frame().nextField();
        }

        return myPendingField != NO_FIELD;
    }

    /**
     * Moves to the next field's value, returning the field's name.
     *
     * @return The field name
     * @throws JsonDataException If the object has no more fields
     */
    String nextField() {
        if (!hasNextField()) {
            throw new JsonDataException("No more fields at " + LOCATION);
        }

        final Map.Entry<String, JsonTree> field = myPendingField;

        myCurrent = field.getValue();
        myPendingField = NO_FIELD;

        return field.getKey();
    }

    /**
     * Returns the innermost open object or array.
     *
     * @return The innermost frame
     * @throws JsonDataException If no object or array is open
     */
    private Frame frame() {
        final Frame frame = myFrames.peek();

        if (frame == null) {
            throw new JsonDataException("No open object or array at " + LOCATION);
        }

        return frame;
    }

    /**
     * An open object or array. The iterator that doesn't apply to the container is empty.
     */
    private static final class Frame {

        /** The remaining fields of an object. */
        private final Iterator<Map.Entry<String, JsonTree>> myFields;

        /** The remaining elements of an array. */
        private final Iterator<JsonTree> myElements;

        /**
         * Opens an object or array.
         *
         * @param aContainer An object or array tree
         */
        private Frame(final JsonTree aContainer) {
            if (aContainer.isObject()) {
                myFields = aContainer.fields();
                myElements = Collections.emptyIterator();
            } else {
                myFields = Collections.emptyIterator();
                myElements = aContainer.iterator();
            }
        }

        /**
         * Returns the next element of an array.
         *
         * @return The next element, or the consumed marker if there are no more
         */
        private JsonTree nextElement() {
            return myElements.hasNext() ? myElements.next() : CONSUMED;
        }

        /**
         * Returns the next field of an object.
         *
         * @return The next field, or the no-field marker if there are no more
         */
        private Map.Entry<String, JsonTree> nextField() {
            return myFields.hasNext() ? myFields.next() : NO_FIELD;
        }
    }
}
