package info.freelibrary.iiif.presentation.v3.services;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.id.InvalidIdentifierException;

/**
 * Tests the behavior that services share through {@code AbstractService}.
 */
public class AbstractServiceTest {

    /** A service ID. */
    private static final String ID = "https://example.org/service";

    /** A nested service's ID. */
    private static final String NESTED_ID = "https://example.org/nested";

    /** A service type. */
    private static final String SEARCH_TYPE = "SearchService2";

    /**
     * Tests that setting an empty list removes the services a service already has.
     */
    @Test
    public final void testSetServicesEmptyClears() {
        final OtherService3 service = new OtherService3(ID).setServices(new OtherService3(NESTED_ID));

        assertTrue(service.setServices(List.of()).getServices().isEmpty());
    }

    /**
     * Tests that setting a null list throws a {@code NullPointerException}.
     */
    @Test
    public final void testSetServicesNull() {
        final OtherService3 service = new OtherService3(ID);

        assertThrows(NullPointerException.class, () -> service.setServices((List<Service>) null));
    }

    /**
     * Tests that setting the list a service's {@code getServices()} returned keeps its services.
     */
    @Test
    public final void testSetServicesOwnList() {
        final OtherService3 service = new OtherService3(ID).setServices(new OtherService3(NESTED_ID));

        assertEquals(1, service.setServices(service.getServices()).getServices().size());
    }

    /**
     * Tests that a constructor rejects an ID that isn't a valid URI, as {@code setID} does.
     */
    @Test
    public final void testConstructorChecksID() {
        assertThrows(InvalidIdentifierException.class, () -> new OtherService3("not a valid URI"));
    }

    /**
     * Tests that a service that doesn't need an ID can still be created without one.
     */
    @Test
    public final void testConstructorWithoutID() {
        assertTrue(new PhysicalDimsService(1.0, "in").getID().isEmpty());
    }

    /**
     * Tests that services whose type isn't fixed by their class can still have it set.
     */
    @Test
    public final void testSetTypeWhereNotFixed() {
        assertEquals(Optional.of(SEARCH_TYPE), new OtherService3(ID).setType(SEARCH_TYPE).getType());
        assertEquals(Optional.of(SEARCH_TYPE), new GeoJsonService(ID).setType(SEARCH_TYPE).getType());
    }
}
