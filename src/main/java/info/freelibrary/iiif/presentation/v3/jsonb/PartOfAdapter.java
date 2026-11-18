package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.Resource;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * A JSONB adapter for reference and embedded {@code partOf} values.
 */
public final class PartOfAdapter implements JsonAdapter<PartOf> {

    /** The package where IIIF resources are located. */
    private static final String RESOURCE_PACKAGE = "info.freelibrary.iiif.presentation.v3.";

    /** The number of properties in a reference-form {@code partOf}: {@code id} and {@code type}. */
    private static final int REFERENCE_SIZE = 2;

    /** Whether eligible references should be written as URI strings. */
    private final boolean myUseURIs;

    /**
     * Creates a partOf adapter.
     *
     * @param aUseURIs Whether eligible references should be written as URI strings
     */
    public PartOfAdapter(final boolean aUseURIs) {
        myUseURIs = aUseURIs;
    }

    @Override
    public PartOf fromJson(final JsonReader aReader) {
        final Token token = aReader.currentToken();

        if (token == Token.STRING) {
            // A URI link does not carry its IIIF resource type; keep it empty until context supplies one.
            return new PartOf(aReader.readString(), "", false);
        }

        if (token != Token.BEGIN_OBJECT) {
            throw new IllegalArgumentException("Expected a partOf object or URI string");
        }

        final JsonNode node = JacksonBridgeAdapter.readTree(aReader);

        return node.size() == REFERENCE_SIZE ? readReference(node) : readEmbedded(node);
    }

    @Override
    public void toJson(final JsonWriter aWriter, final PartOf aPartOf) {
        final Optional<Object> embeddedResource = aPartOf.getEmbeddedResource().map(Object.class::cast);
        final Optional<String> type = aPartOf.getType();

        if (embeddedResource.isPresent()) {
            JacksonBridgeAdapter.writeRaw(aWriter, embeddedResource.get(), true, myUseURIs);
        } else if (type.isEmpty() || type.get().isEmpty()) {
            if (aPartOf.isObject()) {
                throw new IllegalArgumentException("An object-form partOf requires a type");
            }

            aWriter.value(aPartOf.getID());
        } else if (aPartOf.isObject() || !myUseURIs) {
            aWriter.beginObject();
            aWriter.name(JsonKeys.ID);
            aWriter.value(aPartOf.getID());
            aWriter.name(JsonKeys.TYPE);
            aWriter.value(type.get());
            aWriter.endObject();
        } else {
            aWriter.value(aPartOf.getID());
        }
    }

    /**
     * Reads a reference-form {@code partOf}.
     *
     * @param aNode A {@code partOf} object with two properties
     * @return A reference {@code partOf}
     * @throws IllegalArgumentException If the ID or type is missing
     */
    private PartOf readReference(final JsonNode aNode) {
        final JsonNode id = aNode.get(JsonKeys.ID);
        final JsonNode type = aNode.get(JsonKeys.TYPE);

        if (id == null || type == null) {
            throw new IllegalArgumentException("A referenced partOf requires id and type");
        }

        return new PartOf(id.asText(), type.asText());
    }

    /**
     * Reads an embedded {@code partOf} resource using its IIIF type.
     *
     * @param aNode An embedded resource
     * @return An embedded {@code partOf}
     * @throws IllegalArgumentException If the type is missing or isn't a known IIIF resource
     */
    private PartOf readEmbedded(final JsonNode aNode) {
        final JsonNode type = aNode.get(JsonKeys.TYPE);

        if (type == null || type.asText().isEmpty()) {
            throw new IllegalArgumentException("An embedded partOf requires a type");
        }

        try {
            final Class<?> resourceType = Class.forName(RESOURCE_PACKAGE + type.asText());

            if (!Resource.class.isAssignableFrom(resourceType)) {
                throw new IllegalArgumentException("Not an IIIF resource type: " + type.asText());
            }

            return new PartOf(readResource(aNode, resourceType));
        } catch (final ClassNotFoundException details) {
            throw new IllegalArgumentException("Unable to read embedded partOf type " + type.asText(), details);
        }
    }

    /**
     * Reads an embedded resource using its runtime type.
     *
     * @param aNode A resource tree
     * @param aType The resource type
     * @return A IIIF resource
     */
    @SuppressWarnings("unchecked")
    private Resource<?> readResource(final JsonNode aNode, final Class<?> aType) {
        return JacksonBridgeAdapter.treeToValue(aNode, (Class<Resource<?>>) aType);
    }
}
