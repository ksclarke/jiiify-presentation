
package info.freelibrary.iiif.presentation.v3.services;

import static java.util.stream.Collectors.toCollection;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.id.InvalidIdentifierException;
import info.freelibrary.iiif.presentation.v3.id.UriUtils;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.util.warnings.JDK;
import info.freelibrary.util.warnings.PMD;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * An abstract service class that specific services can extend.
 */
@SuppressWarnings({ PMD.ABSTRACT_CLASS_WITHOUT_ABSTRACT_METHOD })
abstract class AbstractService<T extends AbstractService<T>> {

    /** This service's ID. */
    private String myID;

    /** The service's profile. */
    private Service.Profile myProfile;

    /** A list of services related to this service. */
    private List<Service> myServices;

    /** The service's type. */
    private String myType;

    /**
     * Creates an empty service, for a subclass to fill in.
     */
    protected AbstractService() {
        // This is intentionally left empty
    }

    /**
     * Creates a new service from the supplied ID and type.
     *
     * @param aID A service ID, or {@code null} for a service that doesn't have one
     * @param aType A service type
     * @throws InvalidIdentifierException If the ID isn't a valid URI
     */
    protected AbstractService(final String aID, final String aType) {
        // In theory, both should be required (according to the spec), but there are exceptions in practice:
        // e.g., ExternalCookieService1 (has an optional ID) and GeoJsonService (has an optional type).
        myType = aType;

        if (aID != null) {
            myID = UriUtils.checkID(aID, false);
        }
    }

    /**
     * Creates a new service from the supplied profile, ID, and type.
     *
     * @param aID A service ID, or {@code null} for a service that doesn't have one
     * @param aType A service type
     * @param aProfile A service profile
     * @throws InvalidIdentifierException If the ID isn't a valid URI
     */
    protected AbstractService(final String aID, final String aType, final Service.Profile aProfile) {
        this(aID, aType);
        myProfile = Objects.requireNonNull(aProfile);
    }

    /**
     * Gets the service ID.
     *
     * @return The service ID
     */
    public Optional<String> getID() {
        return Optional.ofNullable(myID);
    }

    /**
     * Gets the service profile.
     *
     * @return The service profile, if one exists
     */
    public Optional<Service.Profile> getProfile() {
        return Optional.ofNullable(myProfile);
    }

    /**
     * Gets the services related to this service.
     *
     * @return A list of services related to this service
     */
    public List<Service> getServices() {
        if (myServices == null) {
            myServices = new ArrayList<>();
        }

        return myServices;
    }

    /**
     * Gets the service type.
     *
     * @return The service type
     */
    public Optional<String> getType() {
        return Optional.ofNullable(myType);
    }

    /**
     * Sets the service ID.
     *
     * @param aID A service ID
     * @return This service
     * @throws InvalidIdentifierException If the ID isn't a valid URI
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setID(final String aID) {
        myID = UriUtils.checkID(aID, false);
        return (T) this;
    }

    /**
     * Sets services related to this service.
     *
     * @param aServiceList A list of services, which replaces any the service already has; an empty list removes them
     * @return This service
     * @throws NullPointerException If the list is null
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setServices(final List<Service> aServiceList) {
        // Copied first, in case the supplied list is the one getServices() returned
        final List<Service> services = new ArrayList<>(Objects.requireNonNull(aServiceList));

        getServices().clear();
        getServices().addAll(services);

        return (T) this;
    }

    /**
     * Sets services related to this service.
     *
     * @param aServiceArray An array of services
     * @return This service
     */
    public T setServices(final Service... aServiceArray) {
        return setServices(Arrays.asList(aServiceArray));
    }

    /**
     * Sets the service type. Only services whose type isn't fixed by their class make this public.
     *
     * @param aType A service type
     * @return This service
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    protected T setType(final String aType) {
        myType = aType;
        return (T) this;
    }

    /**
     * Outputs a JSON string representation of the service.
     */
    @Override
    public String toString() {
        return IIIFJsonb.standard().toJsonPretty(this);
    }

    /**
     * Copies the immutable fields from this service to another service.
     *
     * @param aService The service to copy to
     */
    protected void copyTo(final AbstractService<T> aService) {
        if (myServices != null) {
            aService.myServices = myServices.stream().map(Service::copy).collect(toCollection(ArrayList::new));
        }

        // Copy the immutable fields
        aService.myID = myID;
        aService.myType = myType;
        aService.myProfile = myProfile;
    }
}
