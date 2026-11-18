package info.freelibrary.iiif.presentation.v3.jsonb;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * An avaje adapter for annotations. Reads the annotation's class from its motivation and writes it like the Jackson
 * annotation serializers do.
 */
public class AnnotationAdapter implements JsonAdapter<Annotation<?>> {

    /** The adapter for annotation targets. */
    private final JsonAdapter<Target> myTargetAdapter;

    /** Whether eligible references should be written as URI strings. */
    private final boolean myUseURIs;

    /**
     * Creates an annotation adapter.
     *
     * @param aJsonb The Jsonb instance that supplies the target adapter
     * @param aUseURIs Whether eligible references should be written as URI strings
     */
    public AnnotationAdapter(final Jsonb aJsonb, final boolean aUseURIs) {
        myTargetAdapter = aJsonb.adapter(Target.class);
        myUseURIs = aUseURIs;
    }

    /**
     * Reads an annotation from the stream.
     *
     * @param aReader The JSON reader
     * @return The annotation
     * @throws IllegalArgumentException If the annotation has no ID or no known motivation
     */
    @Override
    public Annotation<?> fromJson(final JsonReader aReader) {
        final Map<String, JsonNode> nodes = new HashMap<>();
        final List<Target> targets = new ArrayList<>();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            final String name = aReader.nextField();

            if (JsonKeys.TARGET.equals(name)) {
                readTargets(aReader, targets);
            } else {
                final JsonNode node = JacksonBridgeAdapter.readTree(aReader);

                if (!node.isNull()) {
                    nodes.put(name, node);
                }
            }
        }

        aReader.endObject();

        final JsonNode id = nodes.get(JsonKeys.ID);

        if (id == null) {
            throw new IllegalArgumentException("An annotation requires an ID");
        }

        final Purpose purpose = AnnotationFactory.purposeOf(nodes.get(JsonKeys.MOTIVATION));
        final Annotation<?> annotation = AnnotationClasses.create(purpose, id.asText(), targets);

        AnnotationFactory.populate(annotation, nodes);

        return annotation;
    }

    /**
     * Writes an annotation to the stream.
     *
     * @param aWriter The JSON writer
     * @param aAnnotation The annotation
     */
    @Override
    public void toJson(final JsonWriter aWriter, final Annotation<?> aAnnotation) {
        AnnotationWriter.write(aWriter, aAnnotation, myTargetAdapter, myUseURIs);
    }

    /**
     * Reads a target value, which may be a single target or an array of targets.
     *
     * @param aReader The JSON reader
     * @param aTargets The list to fill
     */
    private void readTargets(final JsonReader aReader, final List<Target> aTargets) {
        if (aReader.currentToken() == Token.BEGIN_ARRAY) {
            aReader.beginArray();

            while (aReader.hasNextElement()) {
                aTargets.add(myTargetAdapter.fromJson(aReader));
            }

            aReader.endArray();
        } else if (aReader.currentToken() == Token.NULL) {
            aReader.skipValue();
        } else {
            aTargets.add(myTargetAdapter.fromJson(aReader));
        }
    }
}
