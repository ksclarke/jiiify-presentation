package info.freelibrary.iiif.presentation.v3.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;

import org.junit.Test;

/**
 * Tests that the service profiles find a profile from its label in the same way.
 */
public class ProfilesTest {

    /**
     * Tests that a token service profile is found whatever the case of its label.
     */
    @Test
    public final void testTokenProfileIgnoresCase() {
        final String label = AuthTokenService1.Profile.TOKEN_SERVICE.label().toUpperCase(Locale.US);

        assertEquals(Optional.of(AuthTokenService1.Profile.TOKEN_SERVICE), AuthTokenService1.Profile.fromLabel(label));
    }

    /**
     * Tests that a physical dimensions service profile is found whatever the case of its label.
     */
    @Test
    public final void testPhysicalDimsProfileIgnoresCase() {
        final String label = PhysicalDimsService.Profile.DIMS_SERVICE.label().toUpperCase(Locale.US);

        assertEquals(Optional.of(PhysicalDimsService.Profile.DIMS_SERVICE),
                PhysicalDimsService.Profile.fromLabel(label));
    }

    /**
     * Tests that a label that isn't a profile's, or no label, finds nothing.
     */
    @Test
    public final void testUnknownOrNullLabel() {
        assertTrue(ImageService3.Profile.fromLabel("level9").isEmpty());
        assertTrue(ImageService3.Profile.fromLabel(null).isEmpty());
    }

    /**
     * Tests that a profile's URI is made from its label.
     */
    @Test
    public final void testUri() {
        final ImageService2.Profile profile = ImageService2.Profile.LEVEL_TWO;

        assertEquals(URI.create(profile.label()), profile.uri());
    }
}
