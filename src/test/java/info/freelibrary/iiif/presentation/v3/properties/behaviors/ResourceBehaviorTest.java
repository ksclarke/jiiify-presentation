
package info.freelibrary.iiif.presentation.v3.properties.behaviors;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.TestConstants;

/**
 * A test of ResourceBehavior.
 */
public class ResourceBehaviorTest {

    /** The expected values. */
    private static final String[] VALUES = { BehaviorConstants.HIDDEN };

    /**
     * Tests the fromLabel() method.
     */
    @Test
    public final void testFromLabel() {
        assertEquals(ResourceBehavior.HIDDEN, ResourceBehavior.fromLabel(BehaviorConstants.HIDDEN).get());
    }

    /**
     * Test the JSON serialization.
     *
     */
    @Test
    public final void testJsonSerialization() {
        assertEquals(TestConstants.QUOTE + BehaviorConstants.HIDDEN + TestConstants.QUOTE,
                IIIFJsonb.standard().toJson(ResourceBehavior.HIDDEN));
    }

    /**
     * Test the toString() method.
     */
    @Test
    public final void testToString() {
        assertEquals(BehaviorConstants.HIDDEN, ResourceBehavior.HIDDEN.toString());
    }

    /**
     * Tests the RangeBehavior values.
     */
    @Test
    public final void testValues() {
        final ResourceBehavior[] values = ResourceBehavior.values();

        for (int index = 0; index < values.length; index++) {
            assertEquals(VALUES[index], values[index].toString());
        }
    }

}
