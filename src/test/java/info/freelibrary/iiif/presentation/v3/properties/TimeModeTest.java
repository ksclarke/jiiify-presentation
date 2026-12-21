
package info.freelibrary.iiif.presentation.v3.properties;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.TestConstants;

/**
 * Tests for the TimeMode class.
 */
public class TimeModeTest {

    /** Expected values. */
    private static final String[] VALUES = { "loop", "scale", "trim" };

    /**
     * Tests the time mode's JSON serialization.
     *
     */
    @Test
    public final void testJsonSerialization() {
        assertEquals(TestConstants.QUOTE + VALUES[0] + TestConstants.QUOTE,
                IIIFJsonb.standard().toJson(TimeMode.LOOP));
    }

    /**
     * Tests the time mode's toString() method.
     */
    @Test
    public final void testToString() {
        assertEquals(VALUES[0], TimeMode.LOOP.toString());
    }

    /**
     * Tests the TimeMode values.
     */
    @Test
    public final void testValues() {
        final TimeMode[] values = TimeMode.values();

        for (int index = 0; index < VALUES.length; index++) {
            assertEquals(VALUES[index], values[index].toString());
        }
    }

}
