
package info.freelibrary.iiif.presentation.v3.properties.behaviors;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.TestConstants;

/**
 * A test of RangeBehavior.
 */
public class RangeBehaviorTest {

    /** The expected values. */
    private static final String[] VALUES = { //
        BehaviorConstants.AUTO_ADVANCE, //
        BehaviorConstants.CONTINUOUS, //
        BehaviorConstants.INDIVIDUALS, //
        BehaviorConstants.NO_AUTO_ADVANCE, //
        BehaviorConstants.NO_NAV, //
        BehaviorConstants.PAGED, //
        BehaviorConstants.SEQUENCE, //
        BehaviorConstants.THUMBNAIL_NAV, //
        BehaviorConstants.UNORDERED };

    /**
     * Tests the fromLabel() method.
     */
    @Test
    public final void testFromLabel() {
        assertEquals(RangeBehavior.SEQUENCE, RangeBehavior.fromLabel(BehaviorConstants.SEQUENCE).get());
    }

    /**
     * Tests the JSON serialization.
     *
     */
    @Test
    public final void testJsonSerialization() {
        assertEquals(TestConstants.QUOTE + BehaviorConstants.SEQUENCE + TestConstants.QUOTE,
                IIIFJsonb.standard().toJson(RangeBehavior.SEQUENCE));
    }

    /**
     * Test the toString() method.
     */
    @Test
    public final void testToString() {
        assertEquals(BehaviorConstants.SEQUENCE, RangeBehavior.SEQUENCE.toString());
    }

    /**
     * Tests the RangeBehavior values.
     */
    @Test
    public final void testValues() {
        final RangeBehavior[] values = RangeBehavior.values();

        for (int index = 0; index < values.length; index++) {
            assertEquals(VALUES[index], values[index].toString());
        }
    }
}
