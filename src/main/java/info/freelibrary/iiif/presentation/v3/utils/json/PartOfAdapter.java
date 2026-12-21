package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.AnnotationCollection;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.CanvasResource;
import info.freelibrary.iiif.presentation.v3.Collection;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.Resource;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.util.Map;
import java.util.Optional;

/**
 * A JSONB adapter for reference and embedded {@code partOf} values. Embedded resources are written without their
 * {@code @context}, and read by their IIIF type.
 */
public final class PartOfAdapter implements JsonAdapter<PartOf> {

    /** The number of properties in a reference-form {@code partOf}: {@code id} and {@code type}. */
    private static final int REFERENCE_SIZE = 2;

    /** The resource classes that can be embedded in a {@code partOf}, keyed by their IIIF type. */
    private static final Map<String, Class<? extends Resource>> EMBEDDABLE = Map.of(ResourceTypes.MANIFEST,
            Manifest.class, ResourceTypes.COLLECTION, Collection.class, ResourceTypes.CANVAS, Canvas.class,
            ResourceTypes.RANGE, Range.class, ResourceTypes.ANNOTATION_PAGE, AnnotationPage.class,
            ResourceTypes.ANNOTATION_COLLECTION, AnnotationCollection.class);

    /** The JSON builder, used to find the adapters for the embedded resources. */
    private final Jsonb myJsonb;

    /** Whether eligible references should be written as URI strings. */
    private final boolean myUseURIs;

    /** Writes embedded manifests without their contexts. */
    private final ManifestWriter myManifestWriter;

    /** Writes embedded collections without their contexts. */
    private final CollectionWriter myCollectionWriter;

    /**
     * Creates a partOf adapter.
     *
     * @param aJsonb The JSON builder that holds the adapters for the embedded resources
     * @param aUseURIs Whether eligible references should be written as URI strings
     */
    public PartOfAdapter(final Jsonb aJsonb, final boolean aUseURIs) {
        myJsonb = aJsonb;
        myUseURIs = aUseURIs;
        myManifestWriter = new ManifestWriter(aJsonb);
        myCollectionWriter = new CollectionWriter(aJsonb);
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

        final JsonTree node = JsonTrees.read(aReader);

        return isReference(node) ? readReference(node) : readEmbedded(node);
    }

    @Override
    public void toJson(final JsonWriter aWriter, final PartOf aPartOf) {
        final Optional<Resource<?>> embeddedResource = aPartOf.getEmbeddedResource().map(Resource.class::cast);
        final Optional<String> type = aPartOf.getType();

        if (embeddedResource.isPresent()) {
            writeEmbedded(myJsonb, aWriter, embeddedResource.get());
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
     * Checks whether an object is a reference, which has exactly the {@code id} and {@code type} properties.
     *
     * @param aNode A {@code partOf} object
     * @return True if the object is a reference
     */
    private static boolean isReference(final JsonTree aNode) {
        return aNode.size() == REFERENCE_SIZE && aNode.has(JsonKeys.ID) && aNode.has(JsonKeys.TYPE);
    }

    /**
     * Reads a reference-form {@code partOf}.
     *
     * @param aNode A {@code partOf} object with two properties
     * @return A reference {@code partOf}
     * @throws IllegalArgumentException If the ID or type is missing
     */
    private static PartOf readReference(final JsonTree aNode) {
        final JsonTree id = aNode.get(JsonKeys.ID);
        final JsonTree type = aNode.get(JsonKeys.TYPE);

        if (id == null || type == null) {
            throw new IllegalArgumentException("A referenced partOf requires id and type");
        }

        return new PartOf(id.asText(), type.asText());
    }

    /**
     * Reads an embedded {@code partOf} resource, choosing the adapter from its IIIF type.
     *
     * @param aNode An embedded resource
     * @return An embedded {@code partOf}
     * @throws IllegalArgumentException If the type is missing or isn't a supported IIIF resource
     */
    private PartOf readEmbedded(final JsonTree aNode) {
        final JsonTree type = aNode.get(JsonKeys.TYPE);

        if (type == null || type.asText().isEmpty()) {
            throw new IllegalArgumentException("An embedded partOf requires a type");
        }

        final String name = type.asText();
        final Class<? extends Resource> resourceType = EMBEDDABLE.get(name);

        if (resourceType == null) {
            throw new IllegalArgumentException("Unsupported embedded partOf type: " + name);
        }

        return embed(aNode, resourceType);
    }

    /**
     * Reads an embedded resource with the adapter registered for its class.
     *
     * @param aNode A resource tree
     * @param aType The resource class
     * @return The resource
     */
    @SuppressWarnings({ JDK.UNCHECKED, JDK.RAW_TYPES })
    private PartOf embed(final JsonTree aNode, final Class<? extends Resource> aType) {
        return new PartOf(JsonTrees.bind(myJsonb, aType, aNode));
    }

    /**
     * Writes an embedded resource without its {@code @context}. Manifests, collections and the other resources with a
     * native adapter use it.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The embedded resource
     * @throws IllegalArgumentException If the resource type has no native adapter
     */
    private void writeEmbedded(final Jsonb aJsonb, final JsonWriter aWriter, final Resource<?> aResource) {
        if (aResource instanceof final Manifest manifest) {
            myManifestWriter.writeEmbedded(aJsonb, aWriter, manifest);
        } else if (aResource instanceof final Collection collection) {
            myCollectionWriter.writeEmbedded(aWriter, collection);
        } else if (aResource instanceof final CanvasResource<?> canvas) {
            writeCanvas(aWriter, canvas);
        } else if (aResource instanceof final Range range) {
            myJsonb.adapter(Range.class).toJson(aWriter, range);
        } else if (aResource instanceof final AnnotationPage<?> page) {
            myJsonb.adapter(AnnotationPage.class).toJson(aWriter, page);
        } else if (aResource instanceof final AnnotationCollection annotations) {
            myJsonb.adapter(AnnotationCollection.class).toJson(aWriter, annotations);
        } else {
            throw unsupported(aResource);
        }
    }

    /**
     * Writes an embedded canvas, placeholder canvas or accompanying canvas with its registered adapter.
     *
     * @param aWriter The JSON writer
     * @param aCanvas The embedded canvas
     * @throws IllegalArgumentException If the canvas type has no native adapter
     */
    private void writeCanvas(final JsonWriter aWriter, final CanvasResource<?> aCanvas) {
        if (aCanvas instanceof final Canvas canvas) {
            myJsonb.adapter(Canvas.class).toJson(aWriter, canvas);
        } else if (aCanvas instanceof final PlaceholderCanvas canvas) {
            myJsonb.adapter(PlaceholderCanvas.class).toJson(aWriter, canvas);
        } else if (aCanvas instanceof final AccompanyingCanvas canvas) {
            myJsonb.adapter(AccompanyingCanvas.class).toJson(aWriter, canvas);
        } else {
            throw unsupported(aCanvas);
        }
    }

    /**
     * Creates the exception for an embedded resource that has no native adapter.
     *
     * @param aResource The embedded resource
     * @return The exception to throw
     */
    private static IllegalArgumentException unsupported(final Resource<?> aResource) {
        return new IllegalArgumentException("Unsupported embedded partOf resource: " + aResource.getClass());
    }
}
