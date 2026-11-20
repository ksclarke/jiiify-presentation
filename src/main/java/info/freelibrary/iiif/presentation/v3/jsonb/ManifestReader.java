package info.freelibrary.iiif.presentation.v3.jsonb;

import java.net.URI;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import io.avaje.jsonb.Jsonb;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.NavDate;
import info.freelibrary.iiif.presentation.v3.properties.Start;
import info.freelibrary.iiif.presentation.v3.properties.ViewingDirection;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ManifestBehavior;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Builds a manifest from its tree, using only the public model API. Structures and navigation place are still bound by
 * Jackson.
 */
final class ManifestReader {

    /** The JSON key of a structure's ranges. */
    private static final String STRUCTURES = "structures";

    /** The JSON key of the manifest-level services. */
    private static final String SERVICES = "services";

    /** The JSON key of the manifest's navigation place. */
    private static final String NAV_PLACE = "navPlace";

    /** The adapter's JSON builder, used to find the adapters for the values in a manifest. */
    private final Jsonb myJsonb;

    /**
     * Creates a manifest reader.
     *
     * @param aJsonb The JSON builder that holds the adapters for the values in a manifest
     */
    ManifestReader(final Jsonb aJsonb) {
        myJsonb = aJsonb;
    }

    /**
     * Builds a manifest from its tree.
     *
     * @param aNode The manifest tree
     * @return The manifest
     * @throws IllegalArgumentException If the manifest has no ID or no label
     */
    Manifest read(final JsonNode aNode) {
        final Manifest manifest = new Manifest(checkedID(aNode), label(aNode));

        applyContexts(manifest, aNode.get(JsonKeys.CONTEXT));
        applyDirection(manifest, aNode);
        applyStart(manifest, aNode.get(JsonKeys.START));
        applyNavigation(manifest, aNode);
        applyCanvases(manifest, aNode);
        ContentLinks.applyLabelAndLinks(manifest, aNode, ManifestBehavior::fromLabel);
        ContentBridged.applyProviders(manifest, aNode);
        applyStructures(manifest, aNode.get(STRUCTURES));
        applyServices(manifest, aNode.get(SERVICES));
        applyAnnotations(manifest, aNode.get(JsonKeys.ANNOTATIONS));

        return manifest;
    }

    /**
     * Returns the ID of a manifest, which must be present.
     *
     * @param aNode The manifest tree
     * @return The manifest ID
     * @throws IllegalArgumentException If the manifest has no ID
     */
    private static String checkedID(final JsonNode aNode) {
        if (!ContentResourceFactory.has(aNode.get(JsonKeys.ID))) {
            throw new IllegalArgumentException("A manifest requires an ID");
        }

        return aNode.get(JsonKeys.ID).asText();
    }

    /**
     * Returns the label of a manifest, which must be present.
     *
     * @param aNode The manifest tree
     * @return The manifest label
     * @throws IllegalArgumentException If the manifest has no label
     */
    private Label label(final JsonNode aNode) {
        if (!ContentResourceFactory.has(aNode.get(JsonKeys.LABEL))) {
            throw new IllegalArgumentException("A manifest requires a label");
        }

        return myJsonb.type(Label.class).fromJson(aNode.get(JsonKeys.LABEL).toString());
    }

    /**
     * Sets the contexts of a manifest, if the input has any. Otherwise the manifest keeps its default context.
     *
     * @param aManifest The manifest
     * @param aNode The context node, which may be a single URI or an array of URIs
     */
    private static void applyContexts(final Manifest aManifest, final JsonNode aNode) {
        final List<URI> contexts = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode)) {
            contexts.add(URI.create(item.asText()));
        }

        if (!contexts.isEmpty()) {
            aManifest.setContexts(contexts);
        }
    }

    /**
     * Sets the viewing direction of a manifest, if it has one.
     *
     * @param aManifest The manifest
     * @param aNode The manifest tree
     */
    private static void applyDirection(final Manifest aManifest, final JsonNode aNode) {
        if (ContentResourceFactory.has(aNode.get(JsonKeys.VIEWING_DIRECTION))) {
            ViewingDirection.fromLabel(aNode.get(JsonKeys.VIEWING_DIRECTION).asText())
                    .ifPresent(aManifest::setViewingDirection);
        }
    }

    /**
     * Sets the start of a manifest, if it has one.
     *
     * @param aManifest The manifest
     * @param aNode The start node, which may be {@code null}
     */
    private void applyStart(final Manifest aManifest, final JsonNode aNode) {
        if (ContentResourceFactory.has(aNode)) {
            aManifest.setStart(myJsonb.type(Start.class).fromJson(aNode.toString()));
        }
    }

    /**
     * Sets the navigation date and place of a manifest, if it has them.
     *
     * @param aManifest The manifest
     * @param aNode The manifest tree
     */
    private static void applyNavigation(final Manifest aManifest, final JsonNode aNode) {
        final JsonNode navDate = aNode.get(JsonKeys.NAV_DATE);
        final JsonNode navPlace = aNode.get(NAV_PLACE);

        if (ContentResourceFactory.has(navDate)) {
            aManifest.setNavDate(new NavDate(ZonedDateTime.parse(navDate.asText())));
        }

        if (ContentResourceFactory.has(navPlace)) {
            aManifest.setNavPlace(NavPlaceAdapter.fromTree(navPlace));
        }
    }

    /**
     * Sets the canvases, the placeholder and accompanying canvases of a manifest.
     *
     * @param aManifest The manifest
     * @param aNode The manifest tree
     */
    private void applyCanvases(final Manifest aManifest, final JsonNode aNode) {
        final List<Canvas> canvases = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode.get(JsonKeys.ITEMS))) {
            canvases.add(myJsonb.type(Canvas.class).fromJson(item.toString()));
        }

        aManifest.setCanvases(canvases);

        if (ContentResourceFactory.has(aNode.get(JsonKeys.PLACEHOLDER_CANVAS))) {
            aManifest.setPlaceholderCanvas(myJsonb.type(PlaceholderCanvas.class)
                    .fromJson(aNode.get(JsonKeys.PLACEHOLDER_CANVAS).toString()));
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.ACCOMPANYING_CANVAS))) {
            aManifest.setAccompanyingCanvas(myJsonb.type(AccompanyingCanvas.class)
                    .fromJson(aNode.get(JsonKeys.ACCOMPANYING_CANVAS).toString()));
        }
    }

    /**
     * Sets the ranges of a manifest.
     *
     * @param aManifest The manifest
     * @param aNode The structures node, which may be {@code null}
     */
    private void applyStructures(final Manifest aManifest, final JsonNode aNode) {
        final List<Range> ranges = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode)) {
            ranges.add(myJsonb.type(Range.class).fromJson(item.toString()));
        }

        if (!ranges.isEmpty()) {
            aManifest.setRanges(ranges);
        }
    }

    /**
     * Sets the manifest-level services.
     *
     * @param aManifest The manifest
     * @param aNode The services node, which may be {@code null}
     */
    private static void applyServices(final Manifest aManifest, final JsonNode aNode) {
        final List<Service> services = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode)) {
            services.add(ServiceAdapter.fromTree(item));
        }

        if (!services.isEmpty()) {
            aManifest.setServiceDefinitions(services);
        }
    }

    /**
     * Sets the annotation pages of a manifest.
     *
     * @param aManifest The manifest
     * @param aNode The annotations node, which may be {@code null}
     */
    private void applyAnnotations(final Manifest aManifest, final JsonNode aNode) {
        final List<AnnotationPage<WebAnnotation>> pages = new ArrayList<>();

        for (final JsonNode item : ContentResourceFactory.elements(aNode)) {
            pages.add(myJsonb.type(AnnotationPage.class).fromJson(item.toString()));
        }

        if (!pages.isEmpty()) {
            aManifest.setAnnotations(pages);
        }
    }
}
