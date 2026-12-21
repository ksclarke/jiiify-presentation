package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.content.AbstractContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;
import io.avaje.jsonb.Jsonb;

import java.util.ArrayList;
import java.util.List;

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
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aResource The resource
     * @param aNode The resource tree
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    static void apply(final Jsonb aJsonb, final AbstractResource<?> aResource, final JsonTree aNode) {
        final List<AnnotationPage<WebAnnotation>> pages = new ArrayList<>();

        applyProviders(aJsonb, aResource, aNode);
        applyServices(aResource, aNode);
        ContentResourceFactory.elements(aNode.get(JsonKeys.ANNOTATIONS)).forEach(item -> pages.add(
                JsonTrees.bind(aJsonb, AnnotationPage.class, item)));

        if (!pages.isEmpty() && aResource instanceof AbstractContentResource<?> content) {
            content.setAnnotations(pages);
        }
    }

    /**
     * Sets the providers of a resource, if the input has any.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void applyProviders(final Jsonb aJsonb, final AbstractResource<?> aResource, final JsonTree aNode) {
        final List<Provider> providers = new ArrayList<>();

        ContentResourceFactory.elements(aNode.get(JsonKeys.PROVIDER)).forEach(item -> providers.add(
                JsonTrees.bind(aJsonb, Provider.class, item)));

        if (!providers.isEmpty()) {
            aResource.setProviders(providers);
        }
    }

    /**
     * Sets the services of a resource (its {@code service} property), if the input has any.
     *
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void applyServices(final AbstractResource<?> aResource, final JsonTree aNode) {
        final List<Service> services = new ArrayList<>();

        ContentResourceFactory.elements(aNode.get(JsonKeys.SERVICE)).forEach(item -> services.add(
                ServiceAdapter.fromTree(item)));

        if (!services.isEmpty()) {
            aResource.setServices(services);
        }
    }
}
