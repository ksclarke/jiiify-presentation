
package info.freelibrary.iiif.presentation.v3.services;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;
import info.freelibrary.util.StringUtils;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Tests of {@link ExternalCookieService1}.
 */
public class ExternalCookieService1Test {

    /**
     * A unique ID used in testing.
     */
    private static String myID;

    /** The active test's name. */
    @Rule
    public final TestName myTestName = new TestName();

    /**
     * Sets up the testing environment.
     */
    @Before
    public final void setUp() {
        myID = UUID.randomUUID().toString();
    }

    /**
     * Tests ExternalCookieService1's constructor that takes a varargs of services.
     */
    @Test
    public final void testExternalCookieService1ServiceOfQArray() {
        final AuthTokenService1 tokenService = new AuthTokenService1(myID);
        final ExternalCookieService1 cookieService = new ExternalCookieService1().setServices(tokenService);

        assertEquals(1, cookieService.getServices().size());
    }

    /**
     * Tests {@link ExternalCookieService1#getID() getID}.
     */
    @Test
    public final void testGetID() {
        assertTrue(new ExternalCookieService1().getID().isEmpty());
    }

    /**
     * Tests {@link ExternalCookieService1#getProfile() getProfile}.
     */
    @Test
    public final void testGetProfile() {
        assertOptEquals(AuthCookieService.Profile.EXTERNAL, new ExternalCookieService1().getProfile());
    }

    /**
     * Tests {@link ExternalCookieService1#getServices() getServices}.
     */
    @Test
    public final void testGetServicesEmpty() {
        assertEquals(0, new ExternalCookieService1().getServices().size());
    }

    /**
     * Tests {@link ExternalCookieService1#getFailureDescription() getFailureDescription}.
     */
    @Test
    public final void testGetSetFailureDescription() {
        final String failureDescription = UUID.randomUUID().toString();
        final ExternalCookieService1 cookieService =
                new ExternalCookieService1().setFailureDescription(failureDescription);

        assertOptEquals(failureDescription, cookieService.getFailureDescription());
    }

    /**
     * Tests {@link ExternalCookieService1#getFailureHeader() getFailureHeader}.
     */
    @Test
    public final void testGetSetFailureHeader() {
        final String failureHeader = UUID.randomUUID().toString();
        final ExternalCookieService1 cookieService = new ExternalCookieService1().setFailureHeader(failureHeader);

        assertOptEquals(failureHeader, cookieService.getFailureHeader());
    }

    /**
     * Tests {@link ExternalCookieService1#getType() getType}.
     */
    @Test
    public final void testGetType() {
        assertOptEquals(ExternalCookieService1.TYPE, new ExternalCookieService1().getType());
    }

    /**
     * Tests {@link ExternalCookieService1#setID(String) setID}.
     */
    @Test
    public final void testSetIDString() {
        assertOptEquals(myID, new ExternalCookieService1().setID(myID).getID());
    }

    /**
     * Tests {@link ExternalCookieService1#setID(String) setID}.
     */
    @Test
    public final void testSetIDStringMissing() {
        assertTrue(new ExternalCookieService1().getID().isEmpty());
    }

    /**
     * Tests {@link ExternalCookieService1#setServices(List) setServices}.
     */
    @Test
    public final void testSetServicesListOfServiceOfQ() {
        final List<Service> services = new ArrayList<>();
        final AuthTokenService1 tokenService = new AuthTokenService1(myID);
        final ExternalCookieService1 cookieService = new ExternalCookieService1();

        assertTrue(services.add(tokenService));
        assertEquals(1, cookieService.setServices(services).getServices().size());
    }

    /**
     * Tests {@link ExternalCookieService1#setServices(Service[]) setServices}.
     */
    @Test
    public final void testSetServicesServiceOfQArray() {
        final AuthTokenService1 tokenService = new AuthTokenService1(myID);
        final ExternalCookieService1 cookieService = new ExternalCookieService1();

        assertEquals(1, cookieService.setServices(tokenService).getServices().size());
    }

    /**
     * Tests {@link ExternalCookieService1#setType(String) setType}.
     */
    @Test
    public final void testSetTypeString() {
        try {
            new ExternalCookieService1().setType(AuthCookieService.class.getSimpleName());
        } catch (final IllegalArgumentException details) {
            fail(details.getMessage());
        }
    }

    /**
     * Tests {@link ExternalCookieService1#setType(String) setType}.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testSetTypeStringBad() {
        new ExternalCookieService1().setType(UUID.randomUUID().toString());
    }

    /**
     * Tests {@link ExternalCookieService1#toString() toString}.
     */
    @Test
    public final void testToString() throws IOException {
        final String json = StringUtils.read(new File("src/test/resources/json/external-cookie-service.json"));
        final AuthTokenService1 tokenService = new AuthTokenService1(myID);
        final ExternalCookieService1 cookieService = new ExternalCookieService1().setServices(tokenService);

        TestUtils.assertEquals(myTestName, StringUtils.format(json, myID), cookieService.toString());
    }

}
