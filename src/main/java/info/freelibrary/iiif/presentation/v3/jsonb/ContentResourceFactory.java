package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.content.AbstractContentResource;
import info.freelibrary.iiif.presentation.v3.content.DatasetContent;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.ModelContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.properties.RequiredStatement;
import info.freelibrary.iiif.presentation.v3.properties.Summary;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ResourceBehavior;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Binds the image, video, sound, text, dataset and model content resources natively, using only the public model API.
 */
final class ContentResourceFactory {

    /** The configuration that supplies the typed property adapters. */
    static final Jsonb JSONB = IIIFJsonb.standard();

    /** The content classes this factory binds natively. */
    private static final Set<Class<?>> SUPPORTED = Set.of(ImageContent.class, VideoContent.class, SoundContent.class,
            TextContent.class, DatasetContent.class, ModelContent.class);

    /**
     * Prevents instantiation of this helper.
     */
    private ContentResourceFactory() {
        // This intentionally left empty
    }

    /**
     * Checks whether a content class is bound natively by this factory.
     *
     * @param aType A content class
     * @return {@code true} if the class is handled here
     */
    static boolean supports(final Class<?> aType) {
        return SUPPORTED.contains(aType);
    }

    /**
     * Gets the content class for a JSON type.
     *
     * @param aType The JSON type
     * @return The content class, or {@code null} if the type is not one this factory handles
     */
    static Class<?> classOf(final String aType) {
        return switch (aType) {
            case ResourceTypes.IMAGE -> ImageContent.class;
            case ResourceTypes.VIDEO -> VideoContent.class;
            case ResourceTypes.SOUND -> SoundContent.class;
            case ResourceTypes.TEXT -> TextContent.class;
            case ResourceTypes.DATASET -> DatasetContent.class;
            case ResourceTypes.MODEL -> ModelContent.class;
            default -> null;
        };
    }

    /**
     * Creates a content resource of the supplied class from its tree.
     *
     * @param aNode The resource tree
     * @param aType The content class, which must be supported by this factory
     * @return The content resource
     */
    static AbstractContentResource<?> create(final JsonNode aNode, final Class<?> aType) {
        final String id = aNode.path(JsonKeys.ID).asText();
        final AbstractContentResource<?> resource;

        if (aType == ImageContent.class) {
            resource = new ImageContent(id);
        } else if (aType == VideoContent.class) {
            resource = new VideoContent(id);
        } else if (aType == SoundContent.class) {
            resource = new SoundContent(id);
        } else if (aType == TextContent.class) {
            resource = new TextContent(id);
        } else if (aType == DatasetContent.class) {
            resource = new DatasetContent(id);
        } else {
            resource = new ModelContent(id);
        }

        applyContent(resource, aNode);
        applyShared(resource, aNode);

        return resource;
    }

    /**
     * Gets the items of a node that may hold a single value or an array.
     *
     * @param aNode The node, which may be {@code null}
     * @return The items, which is empty if the node is {@code null} or null
     */
    static List<JsonNode> elements(final JsonNode aNode) {
        final List<JsonNode> items = new ArrayList<>();

        if (aNode != null && !aNode.isNull()) {
            if (aNode.isArray()) {
                aNode.forEach(items::add);
            } else {
                items.add(aNode);
            }
        }

        return items;
    }

    /**
     * Checks whether a node is present and not JSON null.
     *
     * @param aNode The node, which may be {@code null}
     * @return {@code true} if the node holds a value
     */
    private static boolean has(final JsonNode aNode) {
        return aNode != null && !aNode.isNull();
    }

    /**
     * Sets the format, languages, dimensions and duration of a content resource.
     *
     * @param aResource The content resource
     * @param aNode The resource tree
     */
    private static void applyContent(final AbstractContentResource<?> aResource, final JsonNode aNode) {
        if (has(aNode.get(JsonKeys.FORMAT))) {
            final MediaType mediaType = MediaTypeAdapter.parse(aNode.get(JsonKeys.FORMAT).asText());

            if (mediaType != null) {
                aResource.setFormat(mediaType);
            }
        }

        for (final JsonNode item : elements(aNode.get(JsonKeys.LANGUAGE))) {
            aResource.getLanguages().add(item.asText());
        }

        if (aResource instanceof ImageContent image) {
            applyWidthHeight(aNode, image::setWidthHeight);
        } else if (aResource instanceof VideoContent video) {
            applyWidthHeight(aNode, video::setWidthHeight);
            applyDuration(aNode, video::setDuration);
        } else if (aResource instanceof SoundContent sound) {
            applyDuration(aNode, sound::setDuration);
        }
    }

    /**
     * Sets the width and height when both are present and positive.
     *
     * @param aNode The resource tree
     * @param aSetter The width and height setter
     */
    private static void applyWidthHeight(final JsonNode aNode, final BiConsumer<Integer, Integer> aSetter) {
        final JsonNode width = aNode.get(JsonKeys.WIDTH);
        final JsonNode height = aNode.get(JsonKeys.HEIGHT);

        if (has(width) && has(height) && width.asInt() > 0 && height.asInt() > 0) {
            aSetter.accept(width.asInt(), height.asInt());
        }
    }

    /**
     * Sets the duration when it's present and positive.
     *
     * @param aNode The resource tree
     * @param aSetter The duration setter
     */
    private static void applyDuration(final JsonNode aNode, final Consumer<Number> aSetter) {
        final JsonNode duration = aNode.get(JsonKeys.DURATION);

        if (has(duration) && duration.asDouble() > 0) {
            aSetter.accept(duration.asDouble());
        }
    }

    /**
     * Sets the properties that all resources share.
     *
     * @param aResource The resource
     * @param aNode The resource tree
     */
    static void applyShared(final AbstractResource<?> aResource, final JsonNode aNode) {
        applyShared(aResource, aNode, ResourceBehavior::fromLabel);
    }

    /**
     * Sets the properties that all resources share, using the supplied parser for behavior labels.
     *
     * @param aResource The resource
     * @param aNode The resource tree
     * @param aBehaviors The parser that maps a behavior label to a behavior
     */
    static void applyShared(final AbstractResource<?> aResource, final JsonNode aNode,
            final Function<String, Optional<? extends Behavior>> aBehaviors) {
        if (has(aNode.get(JsonKeys.LABEL))) {
            aResource.setLabel(JSONB.type(Label.class).fromJson(aNode.get(JsonKeys.LABEL).toString()));
        }

        if (has(aNode.get(JsonKeys.SUMMARY))) {
            aResource.setSummary(JSONB.type(Summary.class).fromJson(aNode.get(JsonKeys.SUMMARY).toString()));
        }

        if (has(aNode.get(JsonKeys.RIGHTS))) {
            aResource.setRights(aNode.get(JsonKeys.RIGHTS).asText());
        }

        if (has(aNode.get(JsonKeys.REQUIRED_STATEMENT))) {
            aResource.setRequiredStatement(JSONB.type(RequiredStatement.class)
                    .fromJson(aNode.get(JsonKeys.REQUIRED_STATEMENT).toString()));
        }

        applyBehaviors(aResource, aNode.get(JsonKeys.BEHAVIOR), aBehaviors);
        ContentLinks.apply(aResource, aNode);
        ContentBridged.apply(aResource, aNode);
    }

    /**
     * Sets the behaviors of a resource.
     *
     * @param aResource The resource
     * @param aNode The behavior node, which may be {@code null}
     * @param aBehaviors The parser that maps a behavior label to a behavior
     */
    private static void applyBehaviors(final AbstractResource<?> aResource, final JsonNode aNode,
            final Function<String, Optional<? extends Behavior>> aBehaviors) {
        final List<Behavior> behaviors = new ArrayList<>();

        for (final JsonNode item : elements(aNode)) {
            behaviors.add(aBehaviors.apply(item.asText()).orElseThrow(
                    () -> new IllegalArgumentException("Unknown behavior: " + item.asText())));
        }

        if (!behaviors.isEmpty()) {
            aResource.setBehaviors(behaviors);
        }
    }

}
