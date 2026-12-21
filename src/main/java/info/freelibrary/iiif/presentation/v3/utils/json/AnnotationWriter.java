package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.ContentStateAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation.Stylesheet;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.properties.TextGranularity;
import info.freelibrary.iiif.presentation.v3.properties.TimeMode;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.net.URI;
import java.util.List;

/**
 * Writes annotations, with their fields in a fixed order.
 */
final class AnnotationWriter {

    /** The number of values that a single-valued field holds. */
    private static final int SINGLE_VALUE = 1;

    /**
     * Prevents instantiation of this writer.
     */
    private AnnotationWriter() {
        // This intentionally left empty
    }

    /**
     * Writes an annotation.
     *
     * @param aWriter The JSON writer
     * @param aAnnotation The annotation
     * @param aJsonb The Jsonb instance that supplies the nested adapters
     * @param aTargetAdapter The adapter for targets
     */
    static void write(final JsonWriter aWriter, final Annotation<?> aAnnotation, final Jsonb aJsonb,
            final JsonAdapter<Target> aTargetAdapter) {
        aWriter.beginObject();

        if (aAnnotation instanceof PaintingAnnotation painting) {
            writePainting(aWriter, painting, aJsonb, aTargetAdapter);
        } else if (aAnnotation instanceof SupplementingAnnotation supplementing) {
            writeSupplementing(aWriter, supplementing, aJsonb, aTargetAdapter);
        } else if (aAnnotation instanceof WebAnnotation web) {
            writeWeb(aJsonb, aWriter, web, aTargetAdapter);
        }

        aWriter.endObject();
    }

    /**
     * Writes a painting annotation.
     *
     * @param aWriter The JSON writer
     * @param aPainting The painting annotation
     * @param aJsonb The Jsonb instance that supplies the nested adapters
     * @param aTargetAdapter The adapter for targets
     */
    private static void writePainting(final JsonWriter aWriter, final PaintingAnnotation aPainting,
            final Jsonb aJsonb, final JsonAdapter<Target> aTargetAdapter) {
        writeHeader(aWriter, aPainting);
        writeMotivation(aWriter, aPainting.getMotivation().orElse(null));
        writeTimeMode(aWriter, aPainting.getTimeMode().orElse(null));
        writeStylesheet(aWriter, aPainting.getStylesheet().orElse(null), aJsonb);
        writeLabel(aWriter, aPainting.getLabel().orElse(null));
        writeBody(aJsonb, aWriter, aPainting.getBody(), aPainting.bodyHasChoice(), aPainting.getBodyID().orElse(null));

        if (!aPainting.getSeeAlsoRefs().isEmpty()) {
            aWriter.name(JsonKeys.SEE_ALSO);
            aWriter.beginArray();

            final JsonAdapter<SeeAlso> seeAlsoAdapter = aJsonb.adapter(SeeAlso.class);

            for (final SeeAlso seeAlso : aPainting.getSeeAlsoRefs()) {
                seeAlsoAdapter.toJson(aWriter, seeAlso);
            }

            aWriter.endArray();
        }

        writeTargets(aWriter, aPainting.getTargets(), aTargetAdapter);
    }

    /**
     * Writes a supplementing annotation.
     *
     * @param aWriter The JSON writer
     * @param aSupplementing The supplementing annotation
     * @param aJsonb The Jsonb instance that supplies the nested adapters
     * @param aTargetAdapter The adapter for targets
     */
    private static void writeSupplementing(final JsonWriter aWriter, final SupplementingAnnotation aSupplementing,
            final Jsonb aJsonb, final JsonAdapter<Target> aTargetAdapter) {
        writeHeader(aWriter, aSupplementing);

        if (aSupplementing.getTextGranularity().isPresent()) {
            aWriter.name(JsonKeys.TEXT_GRANULARITY);
            aJsonb.adapter(TextGranularity.class).toJson(aWriter, aSupplementing.getTextGranularity().get());
        }

        writeMotivation(aWriter, aSupplementing.getMotivation().orElse(null));
        writeLabel(aWriter, aSupplementing.getLabel().orElse(null));
        writeBody(aJsonb, aWriter, aSupplementing.getBody(), aSupplementing.bodyHasChoice(), null);
        writeTargets(aWriter, aSupplementing.getTargets(), aTargetAdapter);
        writeTimeMode(aWriter, aSupplementing.getTimeMode().orElse(null));
    }

    /**
     * Writes a web annotation of any other purpose, including content states.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aWeb The web annotation
     * @param aTargetAdapter The adapter for targets
     */
    private static void writeWeb(final Jsonb aJsonb, final JsonWriter aWriter, final WebAnnotation aWeb,
            final JsonAdapter<Target> aTargetAdapter) {
        if (aWeb instanceof ContentStateAnnotation contentState) {
            writeContexts(aWriter, contentState.getContexts());
        }

        writeHeader(aWriter, aWeb);
        writeMotivation(aWriter, aWeb.getMotivation().orElse(null));
        writeWebStylesheet(aWriter, aWeb.getStylesheet().orElse(null));
        writeLabel(aWriter, aWeb.getLabel().orElse(null));
        writeBody(aJsonb, aWriter, aWeb.getBody(), aWeb.bodyHasChoice(), null);
        writeTargets(aWriter, aWeb.getTargets(), aTargetAdapter);
        writeTimeMode(aWriter, aWeb.getTimeMode().orElse(null));
    }

    /**
     * Writes the {@code @context} of a content state annotation.
     *
     * @param aWriter The JSON writer
     * @param aContexts The context URIs
     */
    private static void writeContexts(final JsonWriter aWriter, final List<URI> aContexts) {
        aWriter.name(JsonKeys.CONTEXT);
        aWriter.beginArray();

        for (final URI context : aContexts) {
            aWriter.value(context.toString());
        }

        aWriter.endArray();
    }

    /**
     * Writes the ID and type that start every annotation.
     *
     * @param aWriter The JSON writer
     * @param aAnnotation The annotation
     * @throws IllegalArgumentException If the ID is missing
     */
    private static void writeHeader(final JsonWriter aWriter, final Annotation<?> aAnnotation) {
        if (aAnnotation.getID() == null) {
            throw new IllegalArgumentException("An annotation requires an ID");
        }

        aWriter.name(JsonKeys.ID);
        aWriter.value(aAnnotation.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.ANNOTATION);
    }

    /**
     * Writes the motivation when one is set.
     *
     * @param aWriter The JSON writer
     * @param aMotivation The motivation, which may be {@code null}
     */
    private static void writeMotivation(final JsonWriter aWriter, final Object aMotivation) {
        if (aMotivation != null) {
            aWriter.name(JsonKeys.MOTIVATION);
            aWriter.value(aMotivation.toString());
        }
    }

    /**
     * Writes the time mode when one is set.
     *
     * @param aWriter The JSON writer
     * @param aTimeMode The time mode, which may be {@code null}
     */
    private static void writeTimeMode(final JsonWriter aWriter, final TimeMode aTimeMode) {
        if (aTimeMode != null) {
            aWriter.name(JsonKeys.TIMEMODE);
            aWriter.value(aTimeMode.toString());
        }
    }

    /**
     * Writes the stylesheet when one is set.
     *
     * @param aWriter The JSON writer
     * @param aStylesheet The stylesheet, which may be {@code null}
     * @param aJsonb The Jsonb instance that supplies the stylesheet adapter
     */
    private static void writeStylesheet(final JsonWriter aWriter, final Stylesheet aStylesheet, final Jsonb aJsonb) {
        if (aStylesheet != null) {
            aWriter.name(JsonKeys.STYLESHEET);
            aJsonb.adapter(Stylesheet.class).toJson(aWriter, aStylesheet);
        }
    }

    /**
     * Writes a web annotation's stylesheet, which the model holds as a string, when one is set.
     *
     * @param aWriter The JSON writer
     * @param aStylesheet The stylesheet text, which may be {@code null}
     */
    private static void writeWebStylesheet(final JsonWriter aWriter, final String aStylesheet) {
        if (aStylesheet != null) {
            aWriter.name(JsonKeys.STYLESHEET);
            aWriter.value(aStylesheet);
        }
    }

    /**
     * Writes the label when one is set.
     *
     * @param aWriter The JSON writer
     * @param aLabel The label, which may be {@code null}
     */
    private static void writeLabel(final JsonWriter aWriter, final Label aLabel) {
        if (aLabel != null) {
            aWriter.name(JsonKeys.LABEL);
            I18nCodec.write(aWriter, aLabel.getI18ns());
        }
    }

    /**
     * Writes the body. A single resource is written as a value; several resources as an array or as a Choice.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResources The body resources
     * @param aChoice Whether the resources form a Choice
     * @param aBodyID The Choice ID, which may be {@code null}
     */
    private static void writeBody(final Jsonb aJsonb, final JsonWriter aWriter,
            final List<ContentResource<?>> aResources, final boolean aChoice, final String aBodyID) {
        if (aResources.isEmpty()) {
            return;
        }

        aWriter.name(JsonKeys.BODY);

        if (aResources.size() == SINGLE_VALUE) {
            writeResource(aJsonb, aWriter, aResources.getFirst());
        } else if (aChoice) {
            aWriter.beginObject();

            if (aBodyID != null) {
                aWriter.name(JsonKeys.ID);
                aWriter.value(aBodyID);
            }

            aWriter.name(JsonKeys.TYPE);
            aWriter.value(ResourceTypes.CHOICE);
            aWriter.name(JsonKeys.ITEMS);
            aWriter.beginArray();
            writeResources(aJsonb, aWriter, aResources);
            aWriter.endArray();
            aWriter.endObject();
        } else {
            aWriter.beginArray();
            writeResources(aJsonb, aWriter, aResources);
            aWriter.endArray();
        }
    }

    /**
     * Writes each resource in a list, with {@code null} written as {@code rdf:nil}.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResources The resources
     */
    private static void writeResources(final Jsonb aJsonb, final JsonWriter aWriter,
            final List<ContentResource<?>> aResources) {
        for (final ContentResource<?> resource : aResources) {
            writeResource(aJsonb, aWriter, resource);
        }
    }

    /**
     * Writes one body resource, with {@code null} written as {@code rdf:nil}.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource, which may be {@code null}
     */
    private static void writeResource(final Jsonb aJsonb, final JsonWriter aWriter,
            final ContentResource<?> aResource) {
        if (aResource == null) {
            aWriter.value(ResourceTypes.RDF_NIL);
        } else {
            ContentResources.write(aJsonb, aWriter, aResource);
        }
    }

    /**
     * Writes the targets. A single target is written as a value; several as an array.
     *
     * @param aWriter The JSON writer
     * @param aTargets The targets
     * @param aTargetAdapter The adapter for targets
     */
    private static void writeTargets(final JsonWriter aWriter, final List<Target> aTargets,
            final JsonAdapter<Target> aTargetAdapter) {
        if (aTargets.size() == SINGLE_VALUE) {
            aWriter.name(JsonKeys.TARGET);
            aTargetAdapter.toJson(aWriter, aTargets.getFirst());
        } else if (aTargets.size() > SINGLE_VALUE) {
            aWriter.name(JsonKeys.TARGET);
            aWriter.beginArray();

            for (final Target target : aTargets) {
                aTargetAdapter.toJson(aWriter, target);
            }

            aWriter.endArray();
        }
    }
}
