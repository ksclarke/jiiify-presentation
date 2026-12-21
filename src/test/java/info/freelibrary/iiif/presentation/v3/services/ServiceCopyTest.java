
package info.freelibrary.iiif.presentation.v3.services;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;

/**
 * Tests {@link Service#copy()} on each of the concrete service classes.
 */
public class ServiceCopyTest {

    /** A test service ID. */
    private static final String ID = "https://example.org/service/1";

    /** A nested test service ID. */
    private static final String NESTED_ID = "https://example.org/service/token";

    /** A test label. */
    private static final String LABEL = "Log in";

    /** A test failure header. */
    private static final String FAILURE_HEADER = "Failed";

    /** A test other service type. */
    private static final String OTHER_TYPE = "Thing";

    /** A test other service profile. */
    private static final String OTHER_PROFILE = "https://example.org/profile";

    /** Inches, as physical dimensions units. */
    private static final String INCHES = "in";

    /** Centimeters, as physical dimensions units. */
    private static final String CENTIMETERS = "cm";

    /**
     * Tests copying an Image API 3 service with all of its lists set.
     */
    @Test
    public void testImageService3Copy() {
        final ImageService3 service = new ImageService3(ID, ImageService3.Profile.LEVEL_ONE);

        fillImageService(service);
        checkImageServiceCopy(service, service.copy());
    }

    /**
     * Tests copying an Image API 2 service with all of its lists set.
     */
    @Test
    public void testImageService2Copy() {
        final ImageService2 service = new ImageService2(ID, ImageService2.Profile.LEVEL_ONE);

        fillImageService(service);
        checkImageServiceCopy(service, service.copy());
    }

    /**
     * Tests copying an image service that has none of its lists set.
     */
    @Test
    public void testImageServiceCopyEmpty() {
        final ImageService3 service = new ImageService3(ID);

        checkCopy(service, service.copy());
    }

    /**
     * Tests copying a login cookie service.
     */
    @Test
    public void testLoginCookieService1Copy() {
        final LoginCookieService1 service = new LoginCookieService1(ID, LABEL);

        fillUserMediatedService(service);
        checkCopy(service, service.copy());
        assertEquals(LABEL, service.copy().getLabel());
    }

    /**
     * Tests copying a click-through cookie service.
     */
    @Test
    public void testClickthroughCookieService1Copy() {
        final ClickthroughCookieService1 service = new ClickthroughCookieService1(ID, LABEL);

        fillUserMediatedService(service);
        checkCopy(service, service.copy());
        assertEquals(LABEL, service.copy().getLabel());
    }

    /**
     * Tests copying a kiosk cookie service.
     */
    @Test
    public void testKioskCookieService1Copy() {
        final KioskCookieService1 service = new KioskCookieService1(ID);

        service.setFailureHeader(FAILURE_HEADER).setFailureDescription("Kiosk access failed")
                .setServices(new AuthTokenService1(NESTED_ID));
        checkCopy(service, service.copy());
    }

    /**
     * Tests copying an external cookie service, with and without its optional ID.
     */
    @Test
    public void testExternalCookieService1Copy() {
        final ExternalCookieService1 service = new ExternalCookieService1();

        service.setFailureHeader(FAILURE_HEADER).setServices(new AuthTokenService1(NESTED_ID));
        checkCopy(service, service.copy());

        service.setID(ID);
        assertOptEquals(ID, service.copy().getID());
    }

    /**
     * Tests copying an auth token service.
     */
    @Test
    public void testAuthTokenService1Copy() {
        final AuthTokenService1 service = new AuthTokenService1(ID);

        checkCopy(service, service.copy());
    }

    /**
     * Tests copying a physical dimensions service, with and without its optional ID.
     */
    @Test
    public void testPhysicalDimsServiceCopy() {
        final PhysicalDimsService service = new PhysicalDimsService(0.0025, INCHES);

        checkCopy(service, service.copy());
        assertEquals(0.0025, service.copy().getPhysicalScale(), 0.0);
        assertEquals(INCHES, service.copy().getPhysicalUnits());

        checkCopy(new PhysicalDimsService(ID, 0.5, CENTIMETERS), new PhysicalDimsService(ID, 0.5, CENTIMETERS).copy());
    }

    /**
     * Tests copying a GeoJSON service.
     */
    @Test
    public void testGeoJsonServiceCopy() {
        final GeoJsonService service = new GeoJsonService(ID);

        checkCopy(service, service.copy());
    }

    /**
     * Tests copying a version 2 other service in each of its constructor forms.
     */
    @Test
    public void testOtherService2Copy() {
        final OtherService.Profile profile = new OtherService.Profile(OTHER_PROFILE);

        checkCopy(new OtherService2(ID), new OtherService2(ID).copy());
        checkCopy(new OtherService2(ID, profile), new OtherService2(ID, profile).copy());
        checkCopy(new OtherService2(ID, OTHER_TYPE), new OtherService2(ID, OTHER_TYPE).copy());

        final OtherService2 service = new OtherService2(ID, OTHER_TYPE, profile).setFormat(MediaType.TEXT_HTML);

        checkCopy(service, service.copy());
        assertOptEquals(MediaType.TEXT_HTML, service.copy().getFormat());
    }

    /**
     * Tests copying a version 3 other service in each of its constructor forms.
     */
    @Test
    public void testOtherService3Copy() {
        final OtherService.Profile profile = new OtherService.Profile(OTHER_PROFILE);

        checkCopy(new OtherService3(ID), new OtherService3(ID).copy());
        checkCopy(new OtherService3(ID, profile), new OtherService3(ID, profile).copy());
        checkCopy(new OtherService3(ID, OTHER_TYPE), new OtherService3(ID, OTHER_TYPE).copy());

        final OtherService3 service = new OtherService3(ID, OTHER_TYPE, profile).setFormat(MediaType.TEXT_HTML);

        checkCopy(service, service.copy());
        assertOptEquals(MediaType.TEXT_HTML, service.copy().getFormat());
    }

    /**
     * Sets every list and dimension on an image service.
     *
     * @param aService An image service
     */
    private static void fillImageService(final ImageService aService) {
        aService.setWidth(6000).setHeight(4000).setProtocol(true);
        aService.setExtraFormats(Format.PNG, Format.WEBP).setExtraQualities(Quality.GRAY);
        aService.setSizes(new Size(150, 100), new Size(600, 400));
        aService.setTiles(new Tile(512, 512, 1, 2, 4));
        aService.setServices(new AuthTokenService1(NESTED_ID));
    }

    /**
     * Sets every optional field on a user-mediated cookie service.
     *
     * @param aService A user-mediated cookie service
     */
    private static void fillUserMediatedService(final UserMediatedCookieService aService) {
        aService.setConfirmLabel("Go").setHeader("Please log in").setDescription("Log in to see this item");
        aService.setFailureHeader(FAILURE_HEADER).setFailureDescription("You could not be logged in");
        aService.setServices(new AuthTokenService1(NESTED_ID));
    }

    /**
     * Checks that a copied image service matches the original and that its lists are its own.
     *
     * @param aOriginal The original image service
     * @param aCopy The copied image service
     */
    private static void checkImageServiceCopy(final ImageService aOriginal, final ImageService aCopy) {
        checkCopy(aOriginal, aCopy);

        assertEquals(2, aCopy.getExtraFormats().size());
        assertEquals(1, aCopy.getExtraQualities().size());
        assertEquals(2, aCopy.getSizes().size());
        assertEquals(1, aCopy.getTiles().size());

        assertNotSame(aOriginal.getSizes().get(0), aCopy.getSizes().get(0));
        assertNotSame(aOriginal.getTiles().get(0), aCopy.getTiles().get(0));

        aCopy.getExtraFormats().clear();
        aCopy.getExtraQualities().clear();
        aCopy.getSizes().clear();
        aCopy.getTiles().clear();

        assertEquals(2, aOriginal.getExtraFormats().size());
        assertEquals(1, aOriginal.getExtraQualities().size());
        assertEquals(2, aOriginal.getSizes().size());
        assertEquals(1, aOriginal.getTiles().size());
    }

    /**
     * Checks that a copy is a different object with the same JSON, and that its nested services are its own.
     *
     * @param aOriginal The original service
     * @param aCopy The copied service
     */
    private static void checkCopy(final Service aOriginal, final Service aCopy) {
        assertNotSame(aOriginal, aCopy);
        assertEquals(aOriginal.getClass(), aCopy.getClass());
        assertEquals(aOriginal.toString(), aCopy.toString());

        final int serviceCount = aOriginal.getServices().size();

        if (serviceCount > 0) {
            assertNotSame(aOriginal.getServices().get(0), aCopy.getServices().get(0));
        }

        aCopy.getServices().clear();
        assertEquals(serviceCount, aOriginal.getServices().size());
        assertTrue(aCopy.getServices().isEmpty());
    }
}
