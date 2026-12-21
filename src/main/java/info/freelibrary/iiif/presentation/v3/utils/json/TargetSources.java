package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.content.CanvasContent;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.DatasetContent;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.ModelContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.TextualBody;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.jsonb.Jsonb;

import java.util.Map;

/**
 * Reads SpecificResource target sources using their IIIF type.
 */
final class TargetSources {

    /** The content resource classes for supported source types. */
    private static final Map<String, Class<?>> SOURCE_TYPES = Map.of(
      ResourceTypes.DATASET, DatasetContent.class, ResourceTypes.IMAGE, ImageContent.class,
      ResourceTypes.MODEL, ModelContent.class, ResourceTypes.SOUND, SoundContent.class,
      ResourceTypes.TEXT, TextContent.class, ResourceTypes.VIDEO, VideoContent.class,
      ResourceTypes.TEXTUAL_BODY, TextualBody.class, ResourceTypes.CANVAS, CanvasContent.class);

    /**
     * Creates a new target source reader.
     */
    private TargetSources() {
        // This intentionally left empty
    }

    /**
     * Deserializes a source value using its IIIF type.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aSource A source value
     * @return A content resource
     * @throws IllegalArgumentException If the source has an unsupported type or no type and ID
     */
    static ContentResource<?> read(final Jsonb aJsonb, final JsonTree aSource) {
        if (aSource.isTextual()) {
            return new TextContent(aSource.asText());
        }

        final JsonTree typeNode = aSource.get(JsonKeys.TYPE);

        if (typeNode == null || typeNode.asText().isEmpty()) {
            final JsonTree idNode = aSource.get(JsonKeys.ID);

            if (idNode == null) {
                throw new IllegalArgumentException("A target source requires a type or id");
            }

            return new TextContent(idNode.asText());
        }

        final Class<?> sourceClass = SOURCE_TYPES.get(typeNode.asText());

        if (sourceClass == null) {
            throw new IllegalArgumentException("Unsupported target source type: " + typeNode.asText());
        }

        return ContentResources.fromTree(aJsonb, aSource, sourceClass);
    }
}
