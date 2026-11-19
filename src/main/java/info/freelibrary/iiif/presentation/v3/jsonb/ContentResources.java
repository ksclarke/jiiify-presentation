package info.freelibrary.iiif.presentation.v3.jsonb;

import com.fasterxml.jackson.databind.JsonNode;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.content.AbstractContentResource;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.OtherContent;
import info.freelibrary.iiif.presentation.v3.content.TextualBody;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.json.JsonWriter;

/**
 * Reads and writes content resources. Textual bodies are handled natively; other resources still go through Jackson.
 */
final class ContentResources {

    /**
     * Prevents instantiation of this helper.
     */
    private ContentResources() {
        // This intentionally left empty
    }

    /**
     * Binds a content resource tree to the supplied class.
     *
     * @param aNode The resource tree
     * @param aType The content class
     * @return The content resource
     * @throws IllegalArgumentException If the tree cannot be bound
     */
    static ContentResource<?> fromTree(final JsonNode aNode, final Class<?> aType) {
        if (aType == TextualBody.class) {
            return textualBodyFromTree(aNode);
        }

        if (ContentResourceFactory.supports(aType)) {
            return ContentResourceFactory.create(aNode, aType);
        }

        return (ContentResource<?>) JacksonBridgeAdapter.treeToValue(aNode, aType);
    }

    /**
     * Binds a content resource tree whose class is chosen by its type field.
     *
     * @param aNode The resource tree
     * @return The content resource
     */
    static ContentResource<?> fromTypedTree(final JsonNode aNode) {
        final Class<?> type = ContentResourceFactory.classOf(aNode.path(JsonKeys.TYPE).asText());

        return type == null ? (ContentResource<?>) JacksonBridgeAdapter.treeToValue(aNode, ContentResource.class)
                : fromTree(aNode, type);
    }

    /**
     * Writes a content resource, with a textual body or other content written natively.
     *
     * @param aWriter The JSON writer
     * @param aResource The resource, which must not be {@code null}
     */
    static void write(final JsonWriter aWriter, final ContentResource<?> aResource) {
        if (aResource instanceof TextualBody textualBody) {
            writeTextualBody(aWriter, textualBody);
        } else if (aResource instanceof OtherContent otherContent) {
            JacksonBridgeAdapter.writeTree(aWriter, otherContent.getJSON());
        } else if (aResource instanceof AbstractContentResource<?> content
                && ContentResourceFactory.supports(content.getClass())) {
            ContentResourceWriter.write(aWriter, content);
        } else {
            JacksonBridgeAdapter.writeRaw(aWriter, aResource, false, false);
        }
    }

    /**
     * Builds a textual body from its tree.
     *
     * @param aNode The textual body tree
     * @return The textual body
     * @throws IllegalArgumentException If the purpose is unknown
     */
    private static TextualBody textualBodyFromTree(final JsonNode aNode) {
        final TextualBody body = new TextualBody();
        final String id = textOf(aNode.get(JsonKeys.ID));
        final String language = textOf(aNode.get(JsonKeys.LANGUAGE));
        final String format = textOf(aNode.get(JsonKeys.FORMAT));
        final String purpose = textOf(aNode.get(JsonKeys.PURPOSE));

        if (id != null) {
            body.setID(id);
        }

        body.setValue(textOf(aNode.get(JsonKeys.VALUE)));

        if (language != null) {
            body.setLanguage(language);
        }

        if (format != null) {
            final MediaType mediaType = MediaTypeAdapter.parse(format);

            if (mediaType != null) {
                body.setFormat(mediaType);
            }
        }

        if (purpose != null) {
            body.setPurpose(Purpose.fromLabel(purpose).orElseThrow(
                    () -> new IllegalArgumentException("Unknown textual body purpose: " + purpose)));
        }

        return body;
    }

    /**
     * Writes a textual body with the same fields and order as Jackson, omitting empty values.
     *
     * @param aWriter The JSON writer
     * @param aBody The textual body
     */
    private static void writeTextualBody(final JsonWriter aWriter, final TextualBody aBody) {
        final String id = aBody.getID();
        final String value = aBody.getValue();

        aWriter.beginObject();

        if (!id.isEmpty()) {
            aWriter.name(JsonKeys.ID);
            aWriter.value(id);
        }

        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.TEXTUAL_BODY);

        if (value != null && !value.isEmpty()) {
            aWriter.name(JsonKeys.VALUE);
            aWriter.value(value);
        }

        aBody.getLanguage().ifPresent(language -> {
            aWriter.name(JsonKeys.LANGUAGE);
            aWriter.value(language);
        });

        aBody.getFormat().ifPresent(format -> {
            aWriter.name(JsonKeys.FORMAT);
            aWriter.value(format.toString());
        });

        aBody.getPurpose().ifPresent(purpose -> {
            aWriter.name(JsonKeys.PURPOSE);
            aWriter.value(purpose.label());
        });

        aWriter.endObject();
    }

    /**
     * Gets the text of a value node.
     *
     * @param aNode A node, which may be {@code null}
     * @return The text, or {@code null} if the node is missing or null
     */
    private static String textOf(final JsonNode aNode) {
        return aNode == null || aNode.isNull() ? null : aNode.asText();
    }
}
