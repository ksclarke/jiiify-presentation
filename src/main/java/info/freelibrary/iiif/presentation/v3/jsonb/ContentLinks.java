package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.properties.Rendering;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Reads the link, part-of, metadata and thumbnail values of a content resource.
 */
final class ContentLinks {

    /**
     * Prevents instantiation of this helper.
     */
    private ContentLinks() {
        // This intentionally left empty
    }

    /**
     * Sets the link, part-of, metadata and thumbnail values of a resource.
     *
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void apply(final AbstractResource<?> aResource, final JsonNode aNode) {
        final Jsonb jsonb = ContentResourceFactory.JSONB;
        final List<Homepage> homepages = new ArrayList<>();
        final List<SeeAlso> seeAlsos = new ArrayList<>();
        final List<Rendering> renderings = new ArrayList<>();
        final List<PartOf> partOfs = new ArrayList<>();
        final List<Metadata> metadata = new ArrayList<>();
        final List<ContentResource<?>> thumbnails = new ArrayList<>();

        ContentResourceFactory.elements(aNode.get(JsonKeys.HOMEPAGE)).forEach(item -> homepages.add(
                jsonb.type(Homepage.class).fromJson(item.toString())));
        ContentResourceFactory.elements(aNode.get(JsonKeys.SEE_ALSO)).forEach(item -> seeAlsos.add(
                jsonb.type(SeeAlso.class).fromJson(item.toString())));
        ContentResourceFactory.elements(aNode.get(JsonKeys.RENDERING)).forEach(item -> renderings.add(
                jsonb.type(Rendering.class).fromJson(item.toString())));
        ContentResourceFactory.elements(aNode.get(JsonKeys.PART_OF)).forEach(item -> partOfs.add(
                jsonb.type(PartOf.class).fromJson(item.toString())));
        ContentResourceFactory.elements(aNode.get(JsonKeys.METADATA)).forEach(item -> metadata.add(
                jsonb.type(Metadata.class).fromJson(item.toString())));
        ContentResourceFactory.elements(aNode.get(JsonKeys.THUMBNAIL)).forEach(item -> thumbnails.add(
                ContentResources.fromTypedTree(item)));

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
