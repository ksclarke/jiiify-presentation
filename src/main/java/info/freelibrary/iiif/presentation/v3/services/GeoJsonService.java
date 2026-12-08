
package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

/**
 * An external service that provides <a href="http://geojson.org/">GeoJSON</a> information.
 */
public class GeoJsonService extends AbstractService<GeoJsonService> implements Service {

    /** Context for the GeoJsonService service. */
    public static final String CONTEXT = "http://geojson.org/geojson-ld/geojson-context.jsonld";

    /** The GeoJSON service's logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(GeoJsonService.class, MessageCodes.BUNDLE);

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
}
