package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.properties.Rendering;
import info.freelibrary.iiif.presentation.v3.properties.RequiredStatement;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.properties.Summary;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.jsonb.Jsonb;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Reads the label, summary, behaviors, link, part-of, metadata and thumbnail values of a content resource.
 */
final class ContentLinks {

    /**
     * Prevents instantiation of this helper.
     */
    private ContentLinks() {
        // This intentionally left empty
    }

    /**
     * Sets the label, summary, rights, required statement, behaviors and links, but not the providers, services and
     * annotations, which manifests read under different keys.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aResource The resource
     * @param aNode The resource tree
     * @param aBehaviors The parser that maps a behavior label to a behavior
     */
    static void applyLabelAndLinks(final Jsonb aJsonb, final AbstractResource<?> aResource, final JsonTree aNode,
            final Function<String, Optional<? extends Behavior>> aBehaviors) {
        if (ContentResourceFactory.has(aNode.get(JsonKeys.LABEL))) {
            aResource.setLabel(JsonTrees.bind(aJsonb, Label.class, aNode.get(JsonKeys.LABEL)));
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.SUMMARY))) {
            aResource.setSummary(JsonTrees.bind(aJsonb, Summary.class, aNode.get(JsonKeys.SUMMARY)));
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.RIGHTS))) {
            aResource.setRights(aNode.get(JsonKeys.RIGHTS).asText());
        }

        if (ContentResourceFactory.has(aNode.get(JsonKeys.REQUIRED_STATEMENT))) {
            aResource.setRequiredStatement(JsonTrees.bind(aJsonb, RequiredStatement.class,
                    aNode.get(JsonKeys.REQUIRED_STATEMENT)));
        }

        applyBehaviors(aResource, aNode.get(JsonKeys.BEHAVIOR), aBehaviors);
        apply(aJsonb, aResource, aNode);
    }

    /**
     * Sets the behaviors of a resource.
     *
     * @param aResource The resource
     * @param aNode The behavior node, which may be {@code null}
     * @param aBehaviors The parser that maps a behavior label to a behavior
     */
    private static void applyBehaviors(final AbstractResource<?> aResource, final JsonTree aNode,
            final Function<String, Optional<? extends Behavior>> aBehaviors) {
        final List<Behavior> behaviors = new ArrayList<>();

        for (final JsonTree item : ContentResourceFactory.elements(aNode)) {
            behaviors.add(aBehaviors.apply(item.asText()).orElseThrow(
                    () -> new IllegalArgumentException("Unknown behavior: " + item.asText())));
        }

        if (!behaviors.isEmpty()) {
            aResource.setBehaviors(behaviors);
        }
    }

    /**
     * Sets the link, part-of, metadata and thumbnail values of a resource.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void apply(final Jsonb aJsonb, final AbstractResource<?> aResource, final JsonTree aNode) {
        final List<Homepage> homepages = new ArrayList<>();
        final List<SeeAlso> seeAlsos = new ArrayList<>();
        final List<Rendering> renderings = new ArrayList<>();
        final List<PartOf> partOfs = new ArrayList<>();
        final List<Metadata> metadata = new ArrayList<>();
        final List<ContentResource<?>> thumbnails = new ArrayList<>();

        ContentResourceFactory.elements(aNode.get(JsonKeys.HOMEPAGE)).forEach(item -> homepages.add(
                JsonTrees.bind(aJsonb, Homepage.class, item)));
        ContentResourceFactory.elements(aNode.get(JsonKeys.SEE_ALSO)).forEach(item -> seeAlsos.add(
                JsonTrees.bind(aJsonb, SeeAlso.class, item)));
        ContentResourceFactory.elements(aNode.get(JsonKeys.RENDERING)).forEach(item -> renderings.add(
                JsonTrees.bind(aJsonb, Rendering.class, item)));
        ContentResourceFactory.elements(aNode.get(JsonKeys.PART_OF)).forEach(item -> partOfs.add(
                JsonTrees.bind(aJsonb, PartOf.class, item)));
        ContentResourceFactory.elements(aNode.get(JsonKeys.METADATA)).forEach(item -> metadata.add(
                JsonTrees.bind(aJsonb, Metadata.class, item)));
        ContentResourceFactory.elements(aNode.get(JsonKeys.THUMBNAIL)).forEach(item -> thumbnails.add(
                ContentResources.fromTypedTree(aJsonb, item)));

        if (!homepages.isEmpty()) {
            aResource.setHomepages(homepages);
        }

        if (!seeAlsos.isEmpty()) {
            aResource.setSeeAlsoRefs(seeAlsos);
        }

        if (!renderings.isEmpty()) {
            aResource.setRenderings(renderings);
        }

        if (!partOfs.isEmpty()) {
            aResource.setPartOfs(partOfs);
        }

        if (!metadata.isEmpty()) {
            aResource.setMetadata(metadata);
        }

        if (!thumbnails.isEmpty()) {
            aResource.setThumbnails(thumbnails);
        }
    }
}
