
package info.freelibrary.iiif.presentation.v3.services;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static org.junit.Assert.assertEquals;

import java.util.UUID;

import org.junit.Before;
import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.json.Json;

/**
 * Tests of the authorization cookie service.
 */
public class AuthCookieServiceTest {

    /** A test ID. */
    private String myID;

    /** A test label. */
    private String myLabel;

    /**
     * Sets up the testing environment.
     */
    @Before
    public void setup() {
        myID = UUID.randomUUID().toString();
        myLabel = UUID.randomUUID().toString();
    }

    /**
     * Tests getting and setting the confirmation label.
     *
     */
    @Test
    public final void testConfirmationLabel() {
        final LoginCookieService1 service = new LoginCookieService1(myID, UUID.randomUUID().toString());
        final String confirmLabel = "This is a confirmation label";

        service.setConfirmLabel(confirmLabel);
        assertOptEquals(confirmLabel, service.getConfirmLabel());
        assertEquals(confirmLabel, field(service, JsonKeys.CONFIRM_LABEL));
    }

    /**
     * Tests getting the authorization cookie service's context.
     *
     */
    @Test
    public final void testContext() {
        final LoginCookieService1 service = new LoginCookieService1(myID, UUID.randomUUID().toString());
        final String context = field(service, JsonKeys.CONTEXT);

        assertEquals(AbstractCookieService.CONTEXT, context);
    }

    /**
     * Tests getting and setting the description.
     *
     */
    @Test
    public final void testDescription() {
        final LoginCookieService1 service = new LoginCookieService1(myID, UUID.randomUUID().toString());
        final String description = "This is a description";

        service.setDescription(description);
        assertOptEquals(description, service.getDescription());
        assertEquals(description, field(service, JsonKeys.DESCRIPTION));
    }

    /**
     * Tests getting and setting the failure description.
     *
     */
    @Test
    public final void testFailureDescription() {
        final LoginCookieService1 service = new LoginCookieService1(myID, myLabel);
        final String failureDescription = "This is a failure description";

        service.setFailureDescription(failureDescription);
        assertOptEquals(failureDescription, service.getFailureDescription());
        assertEquals(failureDescription, field(service, JsonKeys.FAILURE_DESCRIPTION));
    }

    /**
     * Tests getting and setting the failure header.
     *
     */
    @Test
    public final void testFailureHeader() {
        final LoginCookieService1 service = new LoginCookieService1(myID, UUID.randomUUID().toString());
        final String failureHeader = "This is a failure header";

        service.setFailureHeader(failureHeader);
        assertOptEquals(failureHeader, service.getFailureHeader());
        assertEquals(failureHeader, field(service, JsonKeys.FAILURE_HEADER));
    }

    /**
     * Tests getting and setting the header.
     *
     */
    @Test
    public final void testHeader() {
        final LoginCookieService1 service = new LoginCookieService1(myID, UUID.randomUUID().toString());
        final String header = "This is a header";

        service.setHeader(header);
        assertOptEquals(header, service.getHeader());
        assertEquals(header, field(service, JsonKeys.HEADER));
    }

    /**
     * Tests getting and setting the authorization cookie service's ID.
     *
     */
    @Test
    public final void testID() {
        final LoginCookieService1 service = new LoginCookieService1(myID, UUID.randomUUID().toString());
        final String newID = new StringBuilder(myID).reverse().toString();

        assertEquals(myID, field(service, JsonKeys.V2_ID));

        service.setID(newID);
        assertEquals(newID, field(service, JsonKeys.V2_ID));
        assertEquals(newID, service.getID().get());
    }

    /**
     * Tests getting service label.
     *
     */
    @Test
    public final void testLabel() {
        final String label = "This is a test label";
        final LoginCookieService1 service = new LoginCookieService1(myID, label);

        assertEquals(label, field(service, JsonKeys.LABEL));
        assertEquals(label, service.getLabel());
    }

    /**
     * Tests getting and setting the authorization cookie service's profile.
     *
     */
    @Test
    public final void testProfile() {
        assertEquals(AuthCookieService.Profile.KIOSK, new KioskCookieService1(myID).getProfile().get());
    }

    /**
     * Writes a service as JSON and gets the text of one of its fields.
     *
     * @param aService A service
     * @param aKey The name of a string field
     * @return The field's text
     */
    private static String field(final Service aService, final String aKey) {
        return Json.parse(IIIFJsonb.standard().toJson(aService)).asObject().getString(aKey).orElseThrow();
    }
}
