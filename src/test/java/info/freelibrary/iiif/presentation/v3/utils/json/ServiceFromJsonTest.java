
package info.freelibrary.iiif.presentation.v3.utils.json;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.services.AuthTokenService1;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.services.ClickthroughCookieService1;
import info.freelibrary.iiif.presentation.v3.services.ExternalCookieService1;
import info.freelibrary.iiif.presentation.v3.services.GeoJsonService;
import info.freelibrary.iiif.presentation.v3.services.ImageService2;
import info.freelibrary.iiif.presentation.v3.services.ImageService3;
import info.freelibrary.iiif.presentation.v3.services.KioskCookieService1;
import info.freelibrary.iiif.presentation.v3.services.LoginCookieService1;
import info.freelibrary.iiif.presentation.v3.services.OtherService2;
import info.freelibrary.iiif.presentation.v3.services.OtherService3;
import info.freelibrary.iiif.presentation.v3.services.PhysicalDimsService;
import info.freelibrary.iiif.presentation.v3.services.image.Feature;
import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.ImageAPI;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;

import io.avaje.jsonb.Jsonb;

/**
 * Tests reading services with avaje.
 */
public class ServiceFromJsonTest {

    /** The language tag for English. */
    private static final String ENGLISH = "en";

    /** A search service's label. */
    private static final String SEARCH_LABEL = "Search this book";

    /** An Image API 2 service whose profile object lists extra formats, qualities and a supported feature. */
    private static final String IMAGE_2_PROFILE_OBJECT = """
        {
            "@context": "http://iiif.io/api/image/2/context.json",
            "@id": "https://example.org/image-service/abcd1234",
            "profile": [ "http://iiif.io/api/image/2/level2.json",
                { "formats": [ "png" ], "qualities": [ "gray" ], "supports": [ "mirroring" ] } ]
        }
        """;

    /**
     * Tests deserializing a {@code ClickthroughCookieService1}.
     *
     */
    @Test
    public void testDeserializeAuthClickthrough() {
        final ClickthroughCookieService1 service =
                IIIFJsonb.standard().type(ClickthroughCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "@id": "https://authentication.example.org/clickthrough",
                "profile": "http://iiif.io/api/auth/1/clickthrough",
                "label": "Terms of Use for Example Institution",
                "header": "Restricted Material with Terms of Use",
                "description": "<span>... terms of use ... </span>",
                "confirmLabel": "I Agree",
                "failureHeader": "Terms of Use Not Accepted",
                "failureDescription": "You must accept the terms of use to see the content."
            }
            """);

        assertOptEquals("https://authentication.example.org/clickthrough", service.getID());
    }

    /**
     * Tests deserializing a {@code ClickthroughCookieService1} without an ID.
     *
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializeAuthClickthroughNoID() {
        IIIFJsonb.standard().type(ClickthroughCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "profile": "http://iiif.io/api/auth/1/clickthrough",
                "label": "Terms of Use for Example Institution",
                "header": "Restricted Material with Terms of Use",
                "description": "<span>... terms of use ... </span>",
                "confirmLabel": "I Agree",
                "failureHeader": "Terms of Use Not Accepted",
                "failureDescription": "You must accept the terms of use to see the content."
            }
            """);
    }

    /**
     * Tests deserializing a {@code ClickthroughCookieService1} without a label.
     *
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializeAuthClickthroughNoLabel() {
        IIIFJsonb.standard().type(ClickthroughCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "@id": "https://authentication.example.org/clickthrough",
                "profile": "http://iiif.io/api/auth/1/clickthrough",
                "header": "Restricted Material with Terms of Use",
                "description": "<span>... terms of use ... </span>",
                "confirmLabel": "I Agree",
                "failureHeader": "Terms of Use Not Accepted",
                "failureDescription": "You must accept the terms of use to see the content."
            }
            """);
    }

    /**
     * Tests deserializing a {@code ExternalCookieService1}.
     *
     */
    @Test
    public void testDeserializeAuthExternal() {
        final ExternalCookieService1 service = IIIFJsonb.standard().type(ExternalCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "profile": "http://iiif.io/api/auth/1/external",
                "label": "External Authentication Required",
                "failureHeader": "Restricted Material",
                "failureDescription": "This material is not viewable without prior agreement"
            }
            """);

        assertOptEquals("Restricted Material", service.getFailureHeader());
    }

    /**
     * Tests deserializing a {@code LoginCookieService1}.
     *
     */
    @Test
    public void testDeserializeAuthKiosk() {
        final KioskCookieService1 service = IIIFJsonb.standard().type(KioskCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "@id": "https://authentication.example.org/cookiebaker",
                "profile": "http://iiif.io/api/auth/1/kiosk",
                "label": "Internal cookie granting service",
                "failureHeader": "Ooops!",
                "failureDescription": "Call Bob at ext. 1234 to reboot the cookie server"
            }
            """);

        assertOptEquals("https://authentication.example.org/cookiebaker", service.getID());
    }

    /**
     * Tests deserializing a {@code KioskCookieService1}.
     *
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializeAuthKioskNoID() {
        IIIFJsonb.standard().type(KioskCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "profile": "http://iiif.io/api/auth/1/kiosk",
                "label": "Internal cookie granting service",
                "failureHeader": "Ooops!",
                "failureDescription": "Call Bob at ext. 1234 to reboot the cookie server"
            }
            """);
    }

    /**
     * Tests deserializing a {@code LoginCookieService1}.
     *
     */
    @Test
    public void testDeserializeAuthLogin() {
        final LoginCookieService1 service = IIIFJsonb.standard().type(LoginCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "@id": "https://authentication.example.org/login",
                "profile": "http://iiif.io/api/auth/1/login",
                "label": "Login to Example Institution",
                "header": "Please Log In",
                "description": "Example Institution requires that you log in with your account.",
                "confirmLabel": "Login",
                "failureHeader": "Authentication Failed",
                "failureDescription": "<a href=\\"http://example.org/policy\\">Access Policy</a>"
            }
            """);

        assertOptEquals("Login", service.getConfirmLabel());
        assertOptEquals("Example Institution requires that you log in with your account.", service.getDescription());
        assertOptEquals("Authentication Failed", service.getFailureHeader());
        assertOptEquals("<a href=\"http://example.org/policy\">Access Policy</a>", service.getFailureDescription());
        assertOptEquals("https://authentication.example.org/login", service.getID());
    }

    /**
     * Tests deserializing a {@code LoginCookieService1} without an ID.
     *
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializeAuthLoginNoID() {
        IIIFJsonb.standard().type(LoginCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "profile": "http://iiif.io/api/auth/1/login",
                "label": "Login to Example Institution",
                "header": "Please Log In",
                "description": "Example Institution requires that you log in with your example account.",
                "confirmLabel": "Login",
                "failureHeader": "Authentication Failed",
                "failureDescription": "<a href=\\"http://example.org/policy\\">Access Policy</a>"
            }
            """);
    }

    /**
     * Tests deserializing a {@code GeoJsonService}.
     *
     */
    @Test
    public void testDeserializeGeoJsonService() {
        final GeoJsonService service = IIIFJsonb.standard().type(GeoJsonService.class).fromJson("""
            {
                "@context" : "http://geojson.org/geojson-ld/geojson-context.jsonld",
                "@id" : "http://www.example.org/geojson/paris.json",
                "type": "Feature",
                "properties": {"name": "Paris"},
                "geometry": {
                    "type": "Point",
                    "coordinates" : [48.8567,2.3508]
                }
            }
            """);

        assertOptEquals("http://www.example.org/geojson/paris.json", service.getID());
    }

    /**
     * Tests deserializing a {@code GeoJsonService} that just links to the external service.
     *
     */
    @Test
    public void testDeserializeGeoJsonServiceLinked() {
        final GeoJsonService service = IIIFJsonb.standard().type(GeoJsonService.class).fromJson("""
            {
                "@context" : "http://geojson.org/geojson-ld/geojson-context.jsonld",
                "@id" : "http://www.example.org/geojson/paris-linked.json"
            }
            """);

        assertOptEquals("http://www.example.org/geojson/paris-linked.json", service.getID());
    }

    /**
     * Tests deserializing an {@code ImageService2}.
     */
    @Test
    public void testDeserializeImageService2() {
        final ImageService2 service = IIIFJsonb.standard().type(ImageService2.class).fromJson("""
            {
                "@context" : "http://iiif.io/api/image/2/context.json",
                "@id" : "http://www.example.org/image-service/abcd1234/1E34750D-38DA-4825-A38A-B60A345E591C",
                "protocol" : "http://iiif.io/api/image",
                "width" : 6000,
                "height" : 4000,
                "sizes" : [
                    {"width" : 150, "height" : 100},
                    {"width" : 600, "height" : 400},
                    {"width" : 3000, "height": 2000}
                ],
                "tiles": [
                    {"width" : 512, "scaleFactors" : [1,2,4,8,16]}
                ],
                "profile" : [ "http://iiif.io/api/image/2/level2.json" ]
            }
            """);

        assertOptEquals("http://www.example.org/image-service/abcd1234/1E34750D-38DA-4825-A38A-B60A345E591C",
                service.getID());
    }

    /**
     * Tests deserializing an {@code ImageService3}.
     */
    @Test
    public void testDeserializeImageService3() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abcd1234/1E34750D-38DB-4825-A38A-B60A345E591C",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "maxHeight": 2000,
                "maxWidth": 3000,
                "maxArea": 4000000
            }
            """);

        assertOptEquals("https://example.org/image-service/abcd1234/1E34750D-38DB-4825-A38A-B60A345E591C",
                service.getID());
    }

    /**
     * Tests deserializing an {@code ImageService3} with {@code extraFormats}.
     */
    @Test
    public void testDeserializeImageService3ExtraFormatsEmpty() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc333",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "extraFormats": []
            }
            """);

        assertOptEquals("https://example.org/image-service/abc333", service.getID());
        assertEquals(0, service.getExtraFormats().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with {@code extraFormats}.
     */
    @Test
    public void testDeserializeImageService3ExtraFormatsNoArray() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc334",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "extraFormats": "asdf"
            }
            """);

        assertOptEquals("https://example.org/image-service/abc334", service.getID());
        assertEquals(0, service.getExtraFormats().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with {@code extraQualities}.
     */
    @Test
    public void testDeserializeImageService3ExtraQualitiesEmpty() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc363",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "extraFormats": [ "webp" ],
                "extraQualities": []
            }
            """);

        assertOptEquals("https://example.org/image-service/abc363", service.getID());
        assertEquals(0, service.getExtraQualities().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with {@code extraQualities}.
     */
    @Test
    public void testDeserializeImageService3ExtraQualitiesNoArray() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc636",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "extraFormats": [ "webp" ],
                "extraQualities": "color"
            }
            """);

        assertOptEquals("https://example.org/image-service/abc636", service.getID());
        assertEquals(0, service.getExtraQualities().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with an empty sizes array.
     */
    @Test
    public void testDeserializeImageService3SizesEmpty() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc222",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "sizes": []
            }
            """);

        assertOptEquals("https://example.org/image-service/abc222", service.getID());
        assertEquals(0, service.getSizes().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with sizes not an array.
     */
    @Test
    public void testDeserializeImageService3SizesNoArray() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc111",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "sizes": "width"
            }
            """);

        assertOptEquals("https://example.org/image-service/abc111", service.getID());
        assertEquals(0, service.getSizes().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with an empty tiles array.
     */
    @Test
    public void testDeserializeImageService3TilesEmpty() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc888",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "tiles": []
            }
            """);

        assertOptEquals("https://example.org/image-service/abc888", service.getID());
        assertEquals(0, service.getTiles().size());
    }

    /**
     * Tests deserializing an {@code ImageService3} with tiles not an array.
     */
    @Test
    public void testDeserializeImageService3TilesNoArray() {
        final ImageService3 service = IIIFJsonb.standard().type(ImageService3.class).fromJson("""
            {
                "@context": "http://iiif.io/api/image/3/context.json",
                "id": "https://example.org/image-service/abc000",
                "type": "ImageService3",
                "protocol": "http://iiif.io/api/image",
                "profile": "level2",
                "width": 6000,
                "height": 4000,
                "tiles": "asdf"
            }
            """);

        assertOptEquals("https://example.org/image-service/abc000", service.getID());
        assertEquals(0, service.getTiles().size());
    }

    /**
     * Tests deserializing an {@code OtherService2}.
     */
    @Test
    public void testDeserializeOtherService2() {
        final OtherService2 service = IIIFJsonb.standard().type(OtherService2.class).fromJson("""
            {
                "@id": "https://example.org/service2",
                "@type": "ExampleExtensionService2",
                "profile": "https://example.org/docs/service2"
            }
            """);

        assertOptEquals("https://example.org/service2", service.getID());
        assertOptEquals("ExampleExtensionService2", service.getType());
        assertOptEquals(OtherService2.Profile.fromLabel("https://example.org/docs/service2").get(),
                service.getProfile());
    }

    /**
     * Tests deserializing an {@code OtherService2} without a profile property.
     */
    @Test
    public void testDeserializeOtherService2EmptyProfile() {
        final OtherService2 service = IIIFJsonb.standard().type(OtherService2.class).fromJson("""
            {
                "@id": "https://example.org/service2NoProfile",
                "@type": "ExampleExtensionService2NoProfile",
                "profile": ""
            }
            """);

        assertOptEquals("https://example.org/service2NoProfile", service.getID());
        assertOptEquals("ExampleExtensionService2NoProfile", service.getType());
        assertTrue(service.getProfile().isEmpty());
    }

    /**
     * Tests deserializing an {@code OtherService2} without a type.
     */
    @Test
    public void testDeserializeOtherService2NoType() {
        final OtherService2 service = IIIFJsonb.standard().type(OtherService2.class).fromJson("""
            {
                "id": "https://example.org/service2NoType",
                "profile": "https://example.org/docs/service2NoType"
            }
            """);

        assertOptEquals("https://example.org/service2NoType", service.getID());
        assertTrue(service.getType().isEmpty());
        assertOptEquals(OtherService2.Profile.fromLabel("https://example.org/docs/service2NoType").get(),
                service.getProfile());

    }

    /**
     * Tests deserializing an {@code OtherService2} without a type or profile.
     */
    @Test
    public void testDeserializeOtherService2NoTypeOrProfile() {
        final OtherService2 service = IIIFJsonb.standard().type(OtherService2.class).fromJson("""
            {
                "id": "https://example.org/service2NoTypeNoProfile"
            }
            """);

        assertOptEquals("https://example.org/service2NoTypeNoProfile", service.getID());
        assertTrue(service.getType().isEmpty());
        assertTrue(service.getProfile().isEmpty());

    }

    /**
     * Tests deserializing an {@code OtherService3}.
     */
    @Test
    public void testDeserializeOtherService3() {
        final OtherService3 service = IIIFJsonb.standard().type(OtherService3.class).fromJson("""
            {
                "id": "https://example.org/service3",
                "type": "ExampleExtensionService3",
                "profile": "https://example.org/docs/service3"
            }
            """);

        assertOptEquals("https://example.org/service3", service.getID());
        assertOptEquals("ExampleExtensionService3", service.getType());
        assertOptEquals(OtherService3.Profile.fromLabel("https://example.org/docs/service3").get(),
                service.getProfile());

    }

    /**
     * Tests deserializing an {@code OtherService3} without a profile.
     */
    @Test
    public void testDeserializeOtherService3NoProfile() {
        final OtherService3 service = IIIFJsonb.standard().type(OtherService3.class).fromJson("""
            {
                "id": "https://example.org/service3NoProfile",
                "type": "ExampleExtensionService3NoProfile"
            }
            """);

        assertOptEquals("https://example.org/service3NoProfile", service.getID());
        assertOptEquals("ExampleExtensionService3NoProfile", service.getType());
        assertTrue(service.getProfile().isEmpty());

    }

    /**
     * Tests deserializing a textual {@code OtherService3}.
     */
    @Test
    public void testDeserializeOtherService3Textual() {
        final OtherService3 service = IIIFJsonb.standard().type(OtherService3.class).fromJson("""
            "https://example.org/service3text"
            """);

        assertOptEquals("https://example.org/service3text", service.getID());

    }

    /**
     * Tests deserializing an {@code PhysicalDimsService}.
     */
    @Test
    public void testDeserializePhysicalDimsService() {
        final PhysicalDimsService service = IIIFJsonb.standard().type(PhysicalDimsService.class).fromJson("""
            {
                "@context": "http://iiif.io/api/annex/services/physdim/1/context.json",
                "profile": "http://iiif.io/api/annex/services/physdim",
                "physicalScale": 0.0025,
                "physicalUnits": "in"
            }
            """);

        assertTrue(service.getID().isEmpty());
        assertTrue(service.getType().isEmpty());
        assertEquals(0.0025d, service.getPhysicalScale(), 0.0001d);
        assertEquals("in", service.getPhysicalUnits());
        assertOptEquals(PhysicalDimsService.Profile.DIMS_SERVICE, service.getProfile());
    }

    /**
     * Tests deserializing an {@code PhysicalDimsService} without physical scale.
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializePhysicalDimsServiceNoScale() {
        IIIFJsonb.standard().type(PhysicalDimsService.class).fromJson("""
            {
                "@context": "http://iiif.io/api/annex/services/physdim/1/context.json",
                "profile": "http://iiif.io/api/annex/services/physdim",
                "physicalUnits": "in"
            }
            """);
    }

    /**
     * Tests deserializing an {@code PhysicalDimsService} without physical units.
     */
    @Test(expected = IllegalArgumentException.class)
    public void testDeserializePhysicalDimsServiceNoUnits() {
        IIIFJsonb.standard().type(PhysicalDimsService.class).fromJson("""
            {
                "@context": "http://iiif.io/api/annex/services/physdim/1/context.json",
                "profile": "http://iiif.io/api/annex/services/physdim",
                "physicalScale": 0.0025
            }
            """);
    }

    /**
     * Tests that deserializing an {@code ExternalCookieService1} keeps its ID, which is optional.
     */
    @Test
    public void testDeserializeAuthExternalWithID() {
        final ExternalCookieService1 service = IIIFJsonb.standard().type(ExternalCookieService1.class).fromJson("""
            {
                "@context": "http://iiif.io/api/auth/1/context.json",
                "@id": "https://example.org/external",
                "profile": "http://iiif.io/api/auth/1/external"
            }
            """);

        assertOptEquals("https://example.org/external", service.getID());
    }

    /**
     * Tests that deserializing an {@code AuthTokenService1} keeps its nested services.
     */
    @Test
    public void testDeserializeAuthTokenNestedServices() {
        final AuthTokenService1 service = IIIFJsonb.standard().type(AuthTokenService1.class).fromJson("""
            {
                "@id": "https://example.org/token",
                "profile": "http://iiif.io/api/auth/1/token",
                "service": [ { "@id": "https://example.org/nested", "@type": "Nested" } ]
            }
            """);

        assertEquals(1, service.getServices().size());
    }

    /**
     * Tests that deserializing an {@code ImageService2} reads the extra formats and qualities in its profile object.
     */
    @Test
    public void testDeserializeImageService2ProfileObject() {
        final ImageService2 service = IIIFJsonb.standard().type(ImageService2.class).fromJson(IMAGE_2_PROFILE_OBJECT);

        assertEquals(List.of(Format.PNG), service.getExtraFormats());
        assertEquals(List.of(Quality.GRAY), service.getExtraQualities());
    }

    /**
     * Tests that an {@code ImageService2}'s extra formats and qualities are written back in its profile object, not
     * as the version 3 fields.
     */
    @Test
    public void testRoundTripImageService2ProfileObject() {
        final Jsonb jsonb = IIIFJsonb.standard();
        final String json = jsonb.type(ImageService2.class)
                .toJson(jsonb.type(ImageService2.class).fromJson(IMAGE_2_PROFILE_OBJECT));

        assertTrue(json, json.contains("\"profile\":[\"http://iiif.io/api/image/2/level2.json\","
                + "{\"formats\":[\"png\"],\"qualities\":[\"gray\"],\"supports\":[\"mirroring\"]}]"));
        assertFalse(json, json.contains(ImageAPI.EXTRA_FORMATS));
    }

    /**
     * Tests that an {@code ImageService3}'s largest sizes, preferred formats and extra features are read and written
     * back.
     */
    @Test
    public void testRoundTripImageService3NewFields() {
        final Jsonb jsonb = IIIFJsonb.standard();
        final ImageService3 service = jsonb.type(ImageService3.class).fromJson("""
            {
                "id": "https://example.org/image-service/v3",
                "type": "ImageService3",
                "profile": "level1",
                "preferredFormats": [ "webp", "png" ],
                "extraFeatures": [ "mirroring", "sizeUpscaling" ],
                "maxWidth": 2000,
                "maxHeight": 1500,
                "maxArea": 3000000
            }
            """);
        final String json = jsonb.type(ImageService3.class).toJson(service);

        assertEquals(List.of(Format.WEBP, Format.PNG), service.getPreferredFormats());
        assertEquals(List.of(Feature.MIRRORING, Feature.SIZE_UPSCALING), service.getExtraFeatures());
        assertEquals(OptionalLong.of(3_000_000L), service.getMaxArea());
        assertTrue(json, json.contains("\"preferredFormats\":[\"webp\",\"png\"]"));
        assertTrue(json, json.contains("\"extraFeatures\":[\"mirroring\",\"sizeUpscaling\"]"));
        assertTrue(json, json.contains("\"maxWidth\":2000,\"maxHeight\":1500,\"maxArea\":3000000"));
    }

    /**
     * Tests that an {@code ImageService2}'s largest sizes are read from its profile object and written back there.
     */
    @Test
    public void testRoundTripImageService2MaxSizes() {
        final Jsonb jsonb = IIIFJsonb.standard();
        final ImageService2 service = jsonb.type(ImageService2.class).fromJson("""
            {
                "@id": "https://example.org/image-service/v2",
                "profile": [ "http://iiif.io/api/image/2/level1.json", { "maxWidth": 1000, "maxArea": 500000 } ]
            }
            """);
        final String json = jsonb.type(ImageService2.class).toJson(service);

        assertEquals(OptionalInt.of(1000), service.getMaxWidth());
        assertTrue(json, json.contains("{\"maxWidth\":1000,\"maxArea\":500000}"));
        assertFalse(json, json.contains("\"maxWidth\":1000,\"@"));
    }

    /**
     * Tests that a version 2 service's label, a plain string, is read and written back.
     */
    @Test
    public void testRoundTripOtherService2Label() {
        final String json = """
            {"@id":"https://example.org/search","@type":"SearchService1",\
            "profile":"http://iiif.io/api/search/1/search","label":"Search this book"}""";
        final Jsonb jsonb = IIIFJsonb.standard();
        final OtherService2 service = jsonb.type(OtherService2.class).fromJson(json);

        assertOptEquals(SEARCH_LABEL, service.getLabel());
        assertEquals(json, jsonb.type(OtherService2.class).toJson(service));
    }

    /**
     * Tests that a version 3 service's label, a language map, is read and written back.
     */
    @Test
    public void testRoundTripOtherService3Label() {
        final String json = """
            {"id":"https://example.org/search","type":"SearchService2","label":{"en":["Search this book"]}}""";
        final Jsonb jsonb = IIIFJsonb.standard();
        final OtherService3 service = jsonb.type(OtherService3.class).fromJson(json);

        assertEquals(Optional.of(new Label(ENGLISH, SEARCH_LABEL)), service.getLabel());
        assertEquals(json, jsonb.type(OtherService3.class).toJson(service));
    }
}
