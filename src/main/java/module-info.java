import info.freelibrary.util.warnings.JDK;

/**
 * A Java library for creating and reading IIIF Presentation API 3 resources.
 *
 * <p>
 * {@link info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb} is the entry point for reading and writing JSON.
 * </p>
 */
@SuppressWarnings(JDK.MODULE)
module info.freelibrary.iiif.presentation.v3 {

    // Their types appear in this library's public API, so code that uses this module gets them too
    requires transitive info.freelibrary.util;
    requires transitive io.avaje.jsonb;
    requires transitive org.jsoup;

    // These have no module name of their own; their names come from their jar file names
    requires media.fragments.uri;

    // media-fragments-uri's spatial fragments extend java.awt.geom.Rectangle2D
    requires java.desktop;

    // Annotations that are only needed at compile time
    requires static org.jspecify;

    exports info.freelibrary.iiif.presentation.v3;
    exports info.freelibrary.iiif.presentation.v3.annotation;
    exports info.freelibrary.iiif.presentation.v3.content;
    exports info.freelibrary.iiif.presentation.v3.exts.geo;
    exports info.freelibrary.iiif.presentation.v3.id;
    exports info.freelibrary.iiif.presentation.v3.properties;
    exports info.freelibrary.iiif.presentation.v3.properties.behaviors;
    exports info.freelibrary.iiif.presentation.v3.properties.selectors;
    exports info.freelibrary.iiif.presentation.v3.services;
    exports info.freelibrary.iiif.presentation.v3.services.image;
    exports info.freelibrary.iiif.presentation.v3.utils;
    exports info.freelibrary.iiif.presentation.v3.utils.json;
}
