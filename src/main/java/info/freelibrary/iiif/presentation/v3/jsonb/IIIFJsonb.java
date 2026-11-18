package info.freelibrary.iiif.presentation.v3.jsonb;

import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;

/**
 * Creates avaje-jsonb configurations for the spike.
 */
public final class IIIFJsonb {

    /** A configuration that writes reference links as objects. */
    private static final Jsonb STANDARD_JSONB = create(false);

    /** A configuration that writes reference links as URI strings. */
    private static final Jsonb URI_LINKS_JSONB = create(true);

    /**
     * Creates a new JSONB configuration holder.
     */
    private IIIFJsonb() {
        // This intentionally left empty
    }

    /**
     * Gets a JSONB instance that writes references as objects.
     *
     * @return A JSONB instance
     */
    public static Jsonb standard() {
        return STANDARD_JSONB;
    }

    /**
     * Gets a JSONB instance that writes eligible references as URI strings.
     *
     * @return A JSONB instance
     */
    public static Jsonb uriLinks() {
        return URI_LINKS_JSONB;
    }

    /**
     * Builds a configuration with the requested reference-link behavior.
     *
     * @param aUseURIs Whether eligible references should be written as URI strings
     * @return A configured JSONB instance
     */
    private static Jsonb create(final boolean aUseURIs) {
        return Jsonb.builder()
                .add(PartOf.class, new PartOfAdapter(aUseURIs))
                .add(Target.class, jsonb -> new TargetAdapter(jsonb, aUseURIs))
                .add(Annotation.class, jsonb -> new AnnotationAdapter(jsonb, aUseURIs))
                .build();
    }
}
