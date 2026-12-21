package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.content.AbstractContentResource;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.OtherContent;
import info.freelibrary.iiif.presentation.v3.content.TextualBody;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * Reads and writes content resources. Textual bodies and other content are handled natively, and the content types
 * with an adapter are dispatched to it.
 */
final class ContentResources {

    /** The message for a content resource class that isn't supported. */
    private static final String UNSUPPORTED = "Unsupported content resource: ";

    /**
     * Prevents instantiation of this helper.
     */
    private ContentResources() {
        // This intentionally left empty
    }

    /**
     * Binds a content resource tree to the supplied class.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aNode The resource tree
     * @param aType The content class
     * @return The content resource
     * @throws IllegalArgumentException If the class isn't a supported content resource
     */
    static ContentResource<?> fromTree(final Jsonb aJsonb, final JsonTree aNode, final Class<?> aType) {
        if (aType == TextualBody.class) {
            return textualBodyFromTree(aNode);
        }

        if (aType == OtherContent.class) {
            return new OtherContent(aNode.toString());
        }

        if (aType == SpecificResource.class) {
            return specificResourceFromTree(aJsonb, aNode);
        }

        if (ContentResourceFactory.supports(aType)) {
            return ContentResourceFactory.create(aJsonb, aNode, aType);
        }

        throw new IllegalArgumentException(UNSUPPORTED + aType.getSimpleName());
    }

    /**
     * Binds a content resource tree whose class is chosen by its type field.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aNode The resource tree
     * @return The content resource
     * @throws IllegalArgumentException If the type isn't a supported content resource type
     */
    static ContentResource<?> fromTypedTree(final Jsonb aJsonb, final JsonTree aNode) {
        final Class<?> type = ContentResourceFactory.classOf(aNode.path(JsonKeys.TYPE).asText());

        if (type == null) {
            return new OtherContent(aNode.toString());
        }

        return fromTree(aJsonb, aNode, type);
    }

    /**
     * Writes a content resource, with textual bodies, other content and supported content classes written natively.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource, which must not be {@code null}
     * @throws IllegalArgumentException If the resource isn't a supported content class
     */
    static void write(final Jsonb aJsonb, final JsonWriter aWriter, final ContentResource<?> aResource) {
        if (aResource instanceof TextualBody textualBody) {
            writeTextualBody(aWriter, textualBody);
        } else if (aResource instanceof OtherContent otherContent) {
            JsonTrees.write(aWriter, JsonTrees.parse(otherContent.toJSON()));
        } else if (aResource instanceof SpecificResource specificResource) {
            aJsonb.adapter(Target.class).toJson(aWriter, specificResource);
        } else if (aResource instanceof AbstractContentResource<?> content
                && ContentResourceFactory.supports(content.getClass())) {
            ContentResourceWriter.write(aJsonb, aWriter, content);
        } else {
            throw new IllegalArgumentException(UNSUPPORTED + aResource.getClass().getSimpleName());
        }
    }

    /**
     * Builds a specific resource with the registered target adapter.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aNode The specific resource tree
     * @return The specific resource
     * @throws IllegalArgumentException If the tree isn't a specific resource
     */
    private static SpecificResource specificResourceFromTree(final Jsonb aJsonb, final JsonTree aNode) {
        final Target target = JsonTrees.bind(aJsonb, Target.class, aNode);

        if (target instanceof final SpecificResource specificResource) {
            return specificResource;
        }

        throw new IllegalArgumentException("Not a specific resource: " + aNode);
    }

    /**
     * Builds a textual body from its tree.
     *
     * @param aNode The textual body tree
     * @return The textual body
     * @throws IllegalArgumentException If the purpose is unknown
     */
    private static TextualBody textualBodyFromTree(final JsonTree aNode) {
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
     * Writes a textual body, with its fields in a fixed order, omitting empty values.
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
    private static String textOf(final JsonTree aNode) {
        return aNode == null || aNode.isNull() ? null : aNode.asText();
    }
}
