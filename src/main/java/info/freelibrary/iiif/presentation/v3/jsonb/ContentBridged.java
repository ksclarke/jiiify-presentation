package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.content.AbstractContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Reads the providers, services and annotation pages of a content resource.
 */
final class ContentBridged {

    /**
     * Prevents instantiation of this helper.
     */
    private ContentBridged() {
        // This intentionally left empty
    }

    /**
     * Sets the providers, services and annotations of a resource.
     *
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void apply(final AbstractResource<?> aResource, final JsonNode aNode) {
        final List<Service> services = new ArrayList<>();
        final List<AnnotationPage<WebAnnotation>> pages = new ArrayList<>();

        applyProviders(aResource, aNode);
        ContentResourceFactory.elements(aNode.get(JsonKeys.SERVICE)).forEach(item -> services.add(
                ServiceAdapter.fromTree(item)));
        ContentResourceFactory.elements(aNode.get(JsonKeys.ANNOTATIONS)).forEach(item -> pages.add(
                ContentResourceFactory.JSONB.type(AnnotationPage.class).fromJson(item.toString())));

        if (!services.isEmpty()) {
            aResource.setServices(services);
        }

        if (!pages.isEmpty() && aResource instanceof AbstractContentResource<?> content) {
            content.setAnnotations(pages);
        }
    }

    /**
     * Sets the providers of a resource, if the input has any.
     *
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void applyProviders(final AbstractResource<?> aResource, final JsonNode aNode) {
        final List<Provider> providers = new ArrayList<>();

        ContentResourceFactory.elements(aNode.get(JsonKeys.PROVIDER)).forEach(item -> providers.add(
                ContentResourceFactory.JSONB.type(Provider.class).fromJson(item.toString())));

        if (!providers.isEmpty()) {
            aResource.setProviders(providers);
        }
    }
}
