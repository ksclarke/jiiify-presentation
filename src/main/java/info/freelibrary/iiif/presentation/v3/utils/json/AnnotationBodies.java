package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.content.CanvasContent;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.DatasetContent;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.ModelContent;
import info.freelibrary.iiif.presentation.v3.content.OtherContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.TextualBody;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.jsonb.Jsonb;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads annotation bodies from a tree, following the rules of the annotation deserializers.
 */
final class AnnotationBodies {

    /** The content class for each resource type that the spike binds. */
    private static final Map<String, Class<?>> CONTENT_CLASSES = Map.ofEntries(
            Map.entry(ResourceTypes.SOUND, SoundContent.class),
            Map.entry(ResourceTypes.VIDEO, VideoContent.class),
            Map.entry(ResourceTypes.IMAGE, ImageContent.class),
            Map.entry(ResourceTypes.TEXT, TextContent.class),
            Map.entry(ResourceTypes.DATASET, DatasetContent.class),
            Map.entry(ResourceTypes.MODEL, ModelContent.class),
            Map.entry(ResourceTypes.CANVAS, CanvasContent.class),
            Map.entry(ResourceTypes.TEXTUAL_BODY, TextualBody.class),
            Map.entry(ResourceTypes.SPECIFIC_RESOURCE, SpecificResource.class));

    /**
     * Prevents instantiation of this helper.
     */
    private AnnotationBodies() {
        // This intentionally left empty
    }

    /**
     * Reads the body resources of an annotation.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aNode The body node, which may be {@code null}
     * @return The body resources, where {@code null} marks an {@code rdf:nil} entry
     */
    static List<ContentResource<?>> read(final Jsonb aJsonb, final JsonTree aNode) {
        final List<ContentResource<?>> resources = new ArrayList<>();

        if (aNode == null) {
            return resources;
        }

        if (isNil(aNode)) {
            resources.add(null);
        } else if (aNode.isTextual()) {
            resources.add(new OtherContent(aNode.toString()));
        } else if (aNode.has(JsonKeys.ITEMS)) {
            aNode.get(JsonKeys.ITEMS).forEach(item -> resources.add(readItem(aJsonb, item)));
        } else if (aNode.isArray()) {
            aNode.forEach(item -> resources.add(readItem(aJsonb, item)));
        } else if (aNode.isObject()) {
            resources.add(readItem(aJsonb, aNode));
        }

        return resources;
    }

    /**
     * Checks whether a body node is a Choice.
     *
     * @param aNode The body node, which may be {@code null}
     * @return {@code true} if the body is a Choice
     */
    static boolean isChoice(final JsonTree aNode) {
        if (aNode == null) {
            return false;
        }

        final JsonTree type = aNode.get(JsonKeys.TYPE);

        return type != null && type.isValueNode() && ResourceTypes.CHOICE.equals(type.asText());
    }

    /**
     * Reads one array or object item, treating {@code rdf:nil} as {@code null}.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aNode The item node
     * @return The resource, or {@code null} for {@code rdf:nil}
     */
    private static ContentResource<?> readItem(final Jsonb aJsonb, final JsonTree aNode) {
        if (isNil(aNode)) {
            return null;
        }

        return readResource(aJsonb, aNode.path(JsonKeys.TYPE).asText(), aNode);
    }

    /**
     * Checks whether a node is the {@code rdf:nil} marker.
     *
     * @param aNode The node
     * @return {@code true} if the node is {@code rdf:nil}
     */
    private static boolean isNil(final JsonTree aNode) {
        return aNode.isValueNode() && ResourceTypes.RDF_NIL.equals(aNode.asText());
    }

    /**
     * Binds a body node to the content class for its type.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aType The resource type
     * @param aNode The resource node
     * @return The content resource
     */
    private static ContentResource<?> readResource(final Jsonb aJsonb, final String aType, final JsonTree aNode) {
        if (!CONTENT_CLASSES.containsKey(aType)) {
            return new OtherContent(aNode.toString());
        }

        return readKnown(aJsonb, aNode);
    }

    /**
     * Reads a content resource whose type is one the library models, binding it to that type's class.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aNode The resource node
     * @return The content resource
     * @throws IllegalArgumentException If the resource's type isn't one the library models
     */
    static ContentResource<?> readKnown(final Jsonb aJsonb, final JsonTree aNode) {
        final String typeName = aNode.path(JsonKeys.TYPE).asText();
        final Class<?> type = CONTENT_CLASSES.get(typeName);

        if (type == null) {
            throw new IllegalArgumentException("Unsupported content resource type: " + aNode);
        }

        return ContentResources.fromTree(aJsonb, aNode, type);
    }
}
