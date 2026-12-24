
package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.iiif.presentation.v3.Service;

/**
 * An external service that provides <a href="http://geojson.org/">GeoJSON</a> information.
 */
public final class GeoJsonService extends AbstractService<GeoJsonService> implements Service {

    /** Context for the GeoJsonService service. */
    public static final String CONTEXT = "http://geojson.org/geojson-ld/geojson-context.jsonld";

    /**
     * Creates a <a href="https://iiif.io/api/annex/services/#geojson">GeoJSON service</a>.
     *
     * @param aID The ID of the item to retrieve GeoJSON information about
     */
    public GeoJsonService(final String aID) {
        super(aID, null);
    }

    /**
     * Creates a new GeoJSON service using the supplied one.
     *
     * @param aService A service to copy
     */
    public GeoJsonService(final GeoJsonService aService) {
        super(aService.getID().orElseThrow(), null);
        aService.copyTo(this);
    }

    /**
     * Creates a copy of this service.
     *
     * @return A copy of this service
     */
    @Override
    public GeoJsonService copy() {
        return new GeoJsonService(this);
    }

    /**
     * Gets the GeoJSON service's context.
     *
     * @return The authorization service's context
     */
    public String getContext() {
        return CONTEXT;
    }

    /**
     * Sets the service type.
     *
     * @param aType A service type
     * @return This service
     */
    @Override
    public GeoJsonService setType(final String aType) {
        return super.setType(aType);
    }
}
