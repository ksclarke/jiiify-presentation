
package info.freelibrary.iiif.presentation.v3.services;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.Before;
import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Service;

/**
 * Tests {@link LoginCookieService1}.
 */
public class LoginCookieService1Test {

    /** A unique ID used in testing. */
    private static String myID;

    /** A unique string to use in testing. */
    private static String myLabel;

    /**
     * Sets up the testing environment.
     */
    @Before
    public final void setUp() {
        myID = UUID.randomUUID().toString();
        myLabel = UUID.randomUUID().toString();
    }

    /**
     * Test method for {@link LoginCookieService1#getConfirmLabel()}.
     */
    @Test
    public final void testGetConfirmLabel() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String confirmLabel = UUID.randomUUID().toString();

        assertOptEquals(confirmLabel, service.setConfirmLabel(confirmLabel).getConfirmLabel());
    }

    /**
     * Test method for {@link LoginCookieService1#getDescription()}.
     */
    @Test
    public final void testGetDescription() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String description = UUID.randomUUID().toString();

        assertOptEquals(description, service.setDescription(description).getDescription());
    }

    /**
     * Test method for {@link LoginCookieService1#getFailureDescription()}.
     */
    @Test
    public final void testGetFailureDescription() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String failureDescription = UUID.randomUUID().toString();

        assertOptEquals(failureDescription, service.setFailureDescription(failureDescription).getFailureDescription());
    }

    /**
     * Test method for {@link LoginCookieService1#getFailureHeader()}.
     */
    @Test
    public final void testGetFailureHeader() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String failureHeader = UUID.randomUUID().toString();

        assertOptEquals(failureHeader, service.setFailureHeader(failureHeader).getFailureHeader());
    }

    /**
     * Test method for {@link LoginCookieService1#getHeader()}.
     */
    @Test
    public final void testGetHeader() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String header = UUID.randomUUID().toString();

        assertOptEquals(header, service.setHeader(header).getHeader());
    }

    /**
     * Test method for {@link LoginCookieService1#getID()}.
     */
    @Test
    public final void testGetID() {
        assertOptEquals(myID, new LoginCookieService1(myID, myLabel).getID());
    }

    /**
     * Test method for {@link LoginCookieService1#getLabel()}.
     */
    @Test
    public final void testGetLabel() {
        assertEquals(myLabel, new LoginCookieService1(myID, myLabel).getLabel());
    }

    /**
     * Test method for {@link LoginCookieService1#getProfile()}.
     */
    @Test
    public final void testGetProfile() {
        assertOptEquals(AuthCookieService.Profile.LOGIN, new LoginCookieService1(myID, myLabel).getProfile());
    }

    /**
     * Test method for {@link LoginCookieService1#getType()}.
     */
    @Test
    public final void testGetType() {
        assertOptEquals(LoginCookieService1.TYPE, new LoginCookieService1(myID, myLabel).getType());
    }

    /**
     * Test method for {@link LoginCookieService1#LoginCookieService1(String, String)}.
     */
    @Test
    public final void testLoginCookieService1StringString() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);

        assertOptEquals(myID, service.getID());
        assertEquals(myLabel, service.getLabel());
    }

    /**
     * Test method for {@link LoginCookieService1#setLabel(String)}.
     */
    @Test
    public final void testSetLabelString() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String label = UUID.randomUUID().toString();

        assertEquals(label, service.setLabel(label).getLabel());
    }

    /**
     * Test method for {@link LoginCookieService1#setServices(List)}.
     */
    @Test
    public final void testSetServicesListOfServiceOfQ() {
        final List<Service> services = new ArrayList<>();
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);

        assertTrue(services.add(new AuthTokenService1(myID)));
        assertEquals(1, service.setServices(services).getServices().size());
    }

    /**
     * Test method for {@link LoginCookieService1#setServices(Service[])}.
     */
    @Test
    public final void testSetServicesServiceOfQArray() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        assertEquals(1, service.setServices(new AuthTokenService1(myID)).getServices().size());
    }

    /**
     * Tests that a new service has no header, description or confirmation label.
     */
    @Test
    public final void testNoUserMediatedText() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);

        assertTrue(service.getHeader().isEmpty());
        assertTrue(service.getDescription().isEmpty());
        assertTrue(service.getConfirmLabel().isEmpty());
    }
}
