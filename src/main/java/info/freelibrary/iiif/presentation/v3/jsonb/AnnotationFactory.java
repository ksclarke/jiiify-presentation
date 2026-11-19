package info.freelibrary.iiif.presentation.v3.jsonb;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;

import io.avaje.jsonb.Jsonb;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.ContentStateAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.properties.TextGranularity;
import info.freelibrary.iiif.presentation.v3.properties.TimeMode;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * Chooses the annotation class from its motivation and applies the annotation's shared properties.
 */
final class AnnotationFactory {

    /**
     * Prevents instantiation of this factory.
     */
    private AnnotationFactory() {
        // This intentionally left empty
    }

    /**
     * Gets the first motivation that the project knows how to build.
     *
     * @param aMotivation A motivation node, either a string or an array of strings, which may be {@code null}
     * @return The annotation's purpose
     * @throws IllegalArgumentException If no known motivation is present
     */
    static Purpose purposeOf(final JsonNode aMotivation) {
        final List<JsonNode> labels = new ArrayList<>();

        if (aMotivation != null) {
            if (aMotivation.isArray()) {
                aMotivation.forEach(labels::add);
            } else {
                labels.add(aMotivation);
            }
        }

        for (final JsonNode label : labels) {
            final Optional<Purpose> purpose = Purpose.fromLabel(label.asText());

            if (purpose.isPresent()) {
                return purpose.get();
            }
        }

        throw new IllegalArgumentException("An annotation requires a known motivation");
    }


    /**
     * Applies the body, time mode and label to an annotation, then the remaining values.
     *
     * @param aAnnotation The annotation to populate
     * @param aNodes The annotation's property nodes, keyed by JSON field name
     * @param aJsonb The Jsonb instance that supplies the see also adapter
     */
    static void populate(final Annotation<?> aAnnotation, final Map<String, JsonNode> aNodes, final Jsonb aJsonb) {
        final JsonNode body = aNodes.get(JsonKeys.BODY);
        final JsonNode label = aNodes.get(JsonKeys.LABEL);
        final JsonNode timeMode = aNodes.get(JsonKeys.TIMEMODE);

        aAnnotation.setBody(AnnotationBodies.read(body));
        aAnnotation.setChoice(AnnotationBodies.isChoice(body));

        if (timeMode != null && timeMode.isValueNode()) {
            TimeMode.fromLabel(timeMode.asText()).ifPresent(aAnnotation::setTimeMode);
        }

        if (label != null) {
            aAnnotation.setLabel(new Label(I18nCodec.fromTree(label)));
        }

        populateExtras(aAnnotation, aNodes, aJsonb);
    }

    /**
     * Applies the SeeAlso, stylesheet, context and text granularity values to an annotation.
     *
     * @param aAnnotation The annotation to populate
     * @param aNodes The annotation's property nodes, keyed by JSON field name
     * @param aJsonb The Jsonb instance that supplies the see also adapter
     */
    private static void populateExtras(final Annotation<?> aAnnotation, final Map<String, JsonNode> aNodes,
            final Jsonb aJsonb) {
        final JsonNode seeAlso = aNodes.get(JsonKeys.SEE_ALSO);
        final JsonNode stylesheet = aNodes.get(JsonKeys.STYLESHEET);
        final JsonNode contexts = aNodes.get(JsonKeys.CONTEXT);
        final JsonNode textGranularity = aNodes.get(JsonKeys.TEXT_GRANULARITY);

        if (seeAlso != null && seeAlso.isArray() && aAnnotation instanceof PaintingAnnotation painting) {
            final List<SeeAlso> seeAlsoRefs = new ArrayList<>();

            seeAlso.forEach(item -> seeAlsoRefs.add(aJsonb.type(SeeAlso.class).fromJson(item.toString())));
            painting.setSeeAlsoRefs(seeAlsoRefs);
        }

        if (stylesheet != null) {
            applyStylesheet(aAnnotation, stylesheet);
        }

        if (contexts != null) {
            applyContexts(aAnnotation, contexts);
        }

        if (textGranularity != null && aAnnotation instanceof SupplementingAnnotation supplementing) {
            supplementing.setTextGranularity(new TextGranularity(textGranularity.asText()));
        }
    }

    /**
     * Applies a stylesheet to the annotations that support one.
     *
     * @param aAnnotation The annotation
     * @param aStylesheet The stylesheet node
     */
    private static void applyStylesheet(final Annotation<?> aAnnotation, final JsonNode aStylesheet) {
        if (aAnnotation instanceof PaintingAnnotation painting) {
            painting.setStylesheet(StylesheetAdapter.fromTree(aStylesheet));
        } else if (aAnnotation instanceof WebAnnotation web) {
            web.setStylesheet(aStylesheet.asText());
        }
    }

    /**
     * Applies the {@code @context} URIs of a content state annotation.
     *
     * @param aAnnotation The annotation
     * @param aContexts The context node, either a string or an array of strings
     */
    private static void applyContexts(final Annotation<?> aAnnotation, final JsonNode aContexts) {
        if (aAnnotation instanceof ContentStateAnnotation contentState) {
            final List<URI> contexts = new ArrayList<>();

            if (aContexts.isArray()) {
                aContexts.forEach(context -> contexts.add(URI.create(context.asText())));
            } else {
                contexts.add(URI.create(aContexts.asText()));
            }

            contentState.setContexts(contexts);
        }
    }
}
