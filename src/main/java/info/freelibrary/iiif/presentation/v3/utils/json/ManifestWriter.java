package info.freelibrary.iiif.presentation.v3.utils.json;

import static info.freelibrary.iiif.presentation.v3.utils.JsonKeys.SERVICE;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.Start;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.net.URI;
import java.util.List;

/**
 * Writes a manifest, with its fields in a fixed order, using only the public model API.
 */
final class ManifestWriter {

    /** The JSON key of a structure's ranges. */
    private static final String STRUCTURES = "structures";

    /** The JSON key of the manifest-level services. */
    private static final String SERVICES = "services";

    /** The JSON key of the manifest's navigation place. */
    private static final String NAV_PLACE = "navPlace";

    /** The number of contexts that a manifest writes as a single string rather than an array. */
    private static final int SINGLE_CONTEXT = 1;

    /** The adapter's JSON builder, used to find the adapters for the values in a manifest. */
    private final Jsonb myJsonb;

    /**
     * Creates a manifest writer.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a manifest
     */
    ManifestWriter(final Jsonb aJsonb) {
        myJsonb = aJsonb;
    }

    /**
     * Writes a manifest.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    void write(final Jsonb aJsonb, final JsonWriter aWriter, final Manifest aManifest) {
        writeManifest(aJsonb, aWriter, aManifest, true);
    }

    /**
     * Writes a manifest embedded in a {@code partOf} value, which omits its {@code @context}.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    void writeEmbedded(final Jsonb aJsonb, final JsonWriter aWriter, final Manifest aManifest) {
        writeManifest(aJsonb, aWriter, aManifest, false);
    }

    /**
     * Writes a manifest, optionally with its contexts.
     *
     * @param aJsonb The JSON binding
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     * @param aWithContext Whether to write the manifest's contexts
     */
    private void writeManifest(final Jsonb aJsonb, final JsonWriter aWriter, final Manifest aManifest,
            final boolean aWithContext) {
        aWriter.beginObject();

        if (aWithContext) {
            writeContexts(aWriter, aManifest);
        }

        aWriter.name(JsonKeys.ID);
        aWriter.value(aManifest.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.MANIFEST);
        ContentResourceWriter.writeLabelAndLinks(aJsonb, aWriter, aManifest);
        ContentResourceWriter.writeProviders(aJsonb, aWriter, aManifest);
        writeStart(aWriter, aManifest);
        writeDirection(aWriter, aManifest);
        writeNavigation(aWriter, aManifest);
        writeCanvases(aWriter, aManifest);
        writeStructures(aWriter, aManifest);
        writeServices(aWriter, aManifest);
        writeAnnotations(aWriter, aManifest);
        aWriter.endObject();
    }

    /**
     * Writes the contexts of a manifest. A single context is written as a string, several as an array.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private static void writeContexts(final JsonWriter aWriter, final Manifest aManifest) {
        final List<URI> contexts = aManifest.getContexts();

        if (contexts.size() == SINGLE_CONTEXT) {
            aWriter.name(JsonKeys.CONTEXT);
            aWriter.value(contexts.getFirst().toString());
        } else if (!contexts.isEmpty()) {
            aWriter.name(JsonKeys.CONTEXT);
            aWriter.beginArray();

            for (final URI context : contexts) {
                aWriter.value(context.toString());
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the start of a manifest, if it has one.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private void writeStart(final JsonWriter aWriter, final Manifest aManifest) {
        aManifest.getStart().ifPresent(start -> {
            aWriter.name(JsonKeys.START);
            myJsonb.adapter(Start.class).toJson(aWriter, start);
        });
    }

    /**
     * Writes the viewing direction of a manifest, if it has one.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private static void writeDirection(final JsonWriter aWriter, final Manifest aManifest) {
        aManifest.getViewingDirection().ifPresent(direction -> {
            aWriter.name(JsonKeys.VIEWING_DIRECTION);
            aWriter.value(direction.label());
        });
    }

    /**
     * Writes the navigation date and place of a manifest, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private static void writeNavigation(final JsonWriter aWriter, final Manifest aManifest) {
        aManifest.getNavDate().ifPresent(navDate -> {
            aWriter.name(JsonKeys.NAV_DATE);
            aWriter.value(navDate.getString());
        });

        aManifest.getNavPlace().ifPresent(navPlace -> {
            aWriter.name(NAV_PLACE);
            NavPlaceAdapter.write(aWriter, navPlace);
        });
    }

    /**
     * Writes the items, the placeholder canvas and the accompanying canvas of a manifest. Empty items are omitted.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private void writeCanvases(final JsonWriter aWriter, final Manifest aManifest) {
        aManifest.getPlaceholderCanvas().ifPresent(canvas -> {
            aWriter.name(JsonKeys.PLACEHOLDER_CANVAS);
            myJsonb.adapter(PlaceholderCanvas.class).toJson(aWriter, canvas);
        });

        aManifest.getAccompanyingCanvas().ifPresent(canvas -> {
            aWriter.name(JsonKeys.ACCOMPANYING_CANVAS);
            myJsonb.adapter(AccompanyingCanvas.class).toJson(aWriter, canvas);
        });

        if (!aManifest.getCanvases().isEmpty()) {
            aWriter.name(JsonKeys.ITEMS);
            aWriter.beginArray();

            for (final Canvas canvas : aManifest.getCanvases()) {
                myJsonb.adapter(Canvas.class).toJson(aWriter, canvas);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the ranges of a manifest, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private void writeStructures(final JsonWriter aWriter, final Manifest aManifest) {
        if (!aManifest.getRanges().isEmpty()) {
            aWriter.name(STRUCTURES);
            aWriter.beginArray();

            for (final Range range : aManifest.getRanges()) {
                myJsonb.adapter(Range.class).toJson(aWriter, range);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the manifest-level services, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private static void writeServices(final JsonWriter aWriter, final Manifest aManifest) {
        if (!aManifest.getServices().isEmpty()) {
            aWriter.name(SERVICE);
            aWriter.beginArray();

            for (final Service service : aManifest.getServices()) {
                ServiceWriter.write(aWriter, service);
            }

            aWriter.endArray();
        }

        if (!aManifest.getServiceDefinitions().isEmpty()) {
            aWriter.name(SERVICES);
            aWriter.beginArray();

            for (final Service service : aManifest.getServiceDefinitions()) {
                ServiceWriter.write(aWriter, service);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the annotation pages of a manifest, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aManifest The manifest
     */
    private void writeAnnotations(final JsonWriter aWriter, final Manifest aManifest) {
        if (!aManifest.getAnnotations().isEmpty()) {
            aWriter.name(JsonKeys.ANNOTATIONS);
            aWriter.beginArray();

            for (final AnnotationPage<WebAnnotation> page : aManifest.getAnnotations()) {
                myJsonb.adapter(AnnotationPage.class).toJson(aWriter, page);
            }

            aWriter.endArray();
        }
    }
}
