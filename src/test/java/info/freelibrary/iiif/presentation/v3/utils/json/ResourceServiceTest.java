package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.AnnotationCollection;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.services.OtherService3;
import io.avaje.jsonb.JsonType;

import org.junit.Test;

/**
 * Tests that the resource-level {@code service} property, and the {@code services} property of manifests and
 * collections, survive a round trip through the avaje adapters.
 */
public class ResourceServiceTest {

    /** A test ID. */
    private static final String ID = "https://example.org/iiif/1";

    /** A service ID. */
    private static final String SERVICE_ID = "https://example.org/service/example";

    /** A service definition ID. */
    private static final String DEFINITION_ID = "https://example.org/service/definition";

    /** A test label. */
    private static final Label LABEL = new Label("A label");

    /**
     * Tests a manifest's service and service definitions.
     */
    @Test
    public void testManifest() {
        final Manifest manifest = new Manifest(ID, LABEL);

        manifest.setServices(service(SERVICE_ID));
        manifest.setServiceDefinitions(service(DEFINITION_ID));

        final Manifest found = roundTrip(Manifest.class, manifest);

        assertEquals(SERVICE_ID, found.getServices().getFirst().getID().orElseThrow());
        assertEquals(DEFINITION_ID, found.getServiceDefinitions().getFirst().getID().orElseThrow());
    }

    /**
     * Tests a collection's service and service definitions.
     */
    @Test
    public void testCollection() {
        final Collection collection = new Collection(ID, LABEL);

        collection.setServices(service(SERVICE_ID));
        collection.setServiceDefinitions(service(DEFINITION_ID));

        final Collection found = roundTrip(Collection.class, collection);

        assertEquals(SERVICE_ID, found.getServices().getFirst().getID().orElseThrow());
        assertEquals(DEFINITION_ID, found.getServiceDefinitions().getFirst().getID().orElseThrow());
    }

    /**
     * Tests a range's service.
     */
    @Test
    public void testRange() {
        assertService(roundTrip(Range.class, new Range(ID, LABEL).setServices(service(SERVICE_ID))));
    }

    /**
     * Tests an annotation collection's service.
     */
    @Test
    public void testAnnotationCollection() {
        final AnnotationCollection collection = new AnnotationCollection(ID, LABEL);

        collection.setServices(service(SERVICE_ID));
        assertService(roundTrip(AnnotationCollection.class, collection));
    }

    /**
     * Creates a service of a type the library doesn't otherwise model.
     *
     * @param aID The service ID
     * @return The service
     */
    private static OtherService3 service(final String aID) {
        return new OtherService3(aID, "example");
    }

    /**
     * Checks that a resource read back has the test service.
     *
     * @param aResource The resource
     */
    private static void assertService(final AbstractResource<?> aResource) {
        assertEquals(1, aResource.getServices().size());
        assertEquals(SERVICE_ID, aResource.getServices().getFirst().getID().orElseThrow());
    }

    /**
     * Writes a resource, checks the output has a {@code service} property, and reads it back. Writing the result
     * again must give the same JSON.
     *
     * @param <T> The type of resource
     * @param aClass The resource's class
     * @param aResource The resource
     * @return The resource read back
     */
    private static <T> T roundTrip(final Class<T> aClass, final T aResource) {
        final JsonType<T> type = IIIFJsonb.standard().type(aClass);
        final String json = type.toJson(aResource);
        final T found = type.fromJson(json);

        assertTrue(json, json.contains("\"service\":["));
        assertEquals(json, type.toJson(found));
        return found;
    }
}
