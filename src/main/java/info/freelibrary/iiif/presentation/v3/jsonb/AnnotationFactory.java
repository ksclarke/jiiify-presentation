package info.freelibrary.iiif.presentation.v3.jsonb;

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
import info.freelibrary.iiif.presentation.v3.utils.json.JsonParsingException;
import io.avaje.jsonb.Jsonb;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
     * @throws JsonParsingException If no known motivation is present
     */
    static Purpose purposeOf(final JsonTree aMotivation) {
        final List<JsonTree> labels = new ArrayList<>();

        if (aMotivation != null) {
            if (aMotivation.isArray()) {
                aMotivation.forEach(labels::add);
            } else {
                labels.add(aMotivation);
            }
        }

        for (final JsonTree label : labels) {
            final Optional<Purpose> purpose = Purpose.fromLabel(label.asText());

            if (purpose.isPresent()) {
                return purpose.get();
            }
        }

        throw new JsonParsingException("An annotation requires a known motivation");
    }


    /**
     * Applies the body, time mode and label to an annotation, then the remaining values.
     *
     * @param aAnnotation The annotation to populate
     * @param aNodes The annotation's property nodes, keyed by JSON field name
     * @param aJsonb The Jsonb instance that supplies the see also adapter
     */
    static void populate(final Annotation<?> aAnnotation, final Map<String, JsonTree> aNodes, final Jsonb aJsonb) {
        final JsonTree body = aNodes.get(JsonKeys.BODY);
        final JsonTree label = aNodes.get(JsonKeys.LABEL);
        final JsonTree timeMode = aNodes.get(JsonKeys.TIMEMODE);

        aAnnotation.setBody(AnnotationBodies.read(aJsonb, body));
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
    private static void populateExtras(final Annotation<?> aAnnotation, final Map<String, JsonTree> aNodes,
            final Jsonb aJsonb) {
        final JsonTree seeAlso = aNodes.get(JsonKeys.SEE_ALSO);
        final JsonTree stylesheet = aNodes.get(JsonKeys.STYLESHEET);
        final JsonTree contexts = aNodes.get(JsonKeys.CONTEXT);
        final JsonTree textGranularity = aNodes.get(JsonKeys.TEXT_GRANULARITY);

        if (seeAlso != null && seeAlso.isArray() && aAnnotation instanceof PaintingAnnotation painting) {
            final List<SeeAlso> seeAlsoRefs = new ArrayList<>();

            seeAlso.forEach(item -> seeAlsoRefs.add(JsonTrees.bind(aJsonb, SeeAlso.class, item)));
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
    private static void applyStylesheet(final Annotation<?> aAnnotation, final JsonTree aStylesheet) {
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
    private static void applyContexts(final Annotation<?> aAnnotation, final JsonTree aContexts) {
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
