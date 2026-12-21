package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.content.AbstractContentResource;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.properties.Rendering;
import info.freelibrary.iiif.presentation.v3.properties.RequiredStatement;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.properties.Summary;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.warnings.JDK;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.util.List;

/**
 * Writes the image, video, sound, text, dataset and model content resources natively.
 */
final class ContentResourceWriter {

    /**
     * Prevents instantiation of this helper.
     */
    private ContentResourceWriter() {
        // This intentionally left empty
    }

    /**
     * Writes a content resource. A text resource that has only its ID (and the format its ID implies) is written as
     * that ID.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The content resource
     */
    static void write(final Jsonb aJsonb, final JsonWriter aWriter, final AbstractContentResource<?> aResource) {
        if (aResource instanceof TextContent text && aResource.equals(new TextContent(text.getID()))) {
            aWriter.value(text.getID());
            return;
        }

        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aResource.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aResource.getType()
          .orElseThrow(() -> new IllegalArgumentException("Content resource has no type: " + aResource.getID())));

        writeShared(aJsonb, aWriter, aResource);
        writeContent(aWriter, aResource);
        writeAnnotations(aJsonb, aWriter, aResource);

        aWriter.endObject();
    }

    /**
     * Writes the properties that all resources share, in a fixed order, except the annotation pages.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    static void writeShared(final Jsonb aJsonb, final JsonWriter aWriter, final AbstractResource<?> aResource) {
        writeLabelAndLinks(aJsonb, aWriter, aResource);
        writeBridged(aJsonb, aWriter, aResource);
    }

    /**
     * Writes the label, summary, behavior, links and thumbnails, but not the providers and services, which manifests
     * write under different keys.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    static void writeLabelAndLinks(final Jsonb aJsonb, final JsonWriter aWriter, final AbstractResource<?> aResource) {
        writeLabelAndText(aJsonb, aWriter, aResource);
        writeLinks(aJsonb, aWriter, aResource);
    }

    /**
     * Writes the providers of a resource, if there are any.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    static void writeProviders(final Jsonb aJsonb, final JsonWriter aWriter, final AbstractResource<?> aResource) {
        writeList(aWriter, JsonKeys.PROVIDER, aResource.getProviders(), aJsonb.adapter(Provider.class));
    }

    /**
     * Writes the label, summary, rights, behavior and required statement.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    private static void writeLabelAndText(final Jsonb aJsonb, final JsonWriter aWriter,
      final AbstractResource<?> aResource) {
        aResource.getLabel().ifPresent(
          label -> writeValue(aWriter, JsonKeys.LABEL, label, aJsonb.adapter(Label.class)));
        aResource.getSummary().ifPresent(
          summary -> writeValue(aWriter, JsonKeys.SUMMARY, summary, aJsonb.adapter(Summary.class)));
        aResource.getRights().ifPresent(rights -> writeString(aWriter, JsonKeys.RIGHTS, rights));
        aResource.getRequiredStatement().ifPresent(
          statement -> writeValue(aWriter, JsonKeys.REQUIRED_STATEMENT, statement,
            aJsonb.adapter(RequiredStatement.class)));

        if (!aResource.getBehaviors().isEmpty()) {
            aWriter.name(JsonKeys.BEHAVIOR);
            aWriter.beginArray();

            for (final Behavior behavior : aResource.getBehaviors()) {
                aWriter.value(behavior.label());
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the link, part-of, metadata and thumbnail values.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    private static void writeLinks(final Jsonb aJsonb, final JsonWriter aWriter, final AbstractResource<?> aResource) {
        writeList(aWriter, JsonKeys.HOMEPAGE, aResource.getHomepages(), aJsonb.adapter(Homepage.class));
        writeList(aWriter, JsonKeys.SEE_ALSO, aResource.getSeeAlsoRefs(), aJsonb.adapter(SeeAlso.class));
        writeList(aWriter, JsonKeys.RENDERING, aResource.getRenderings(), aJsonb.adapter(Rendering.class));
        writeList(aWriter, JsonKeys.PART_OF, aResource.getPartOfs(), aJsonb.adapter(PartOf.class));
        writeList(aWriter, JsonKeys.METADATA, aResource.getMetadata(), aJsonb.adapter(Metadata.class));

        if (!aResource.getThumbnails().isEmpty()) {
            aWriter.name(JsonKeys.THUMBNAIL);
            aWriter.beginArray();

            for (final ContentResource<?> thumbnail : aResource.getThumbnails()) {
                ContentResources.write(aJsonb, aWriter, thumbnail);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes the format, languages, dimensions and duration of a content resource.
     *
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    private static void writeContent(final JsonWriter aWriter, final AbstractContentResource<?> aResource) {
        aResource.getFormat().ifPresent(format -> writeString(aWriter, JsonKeys.FORMAT, format.toString()));

        final List<String> languages = aResource.getLanguages();

        if (languages.size() == 1 && !(aResource instanceof TextContent)) {
            writeString(aWriter, JsonKeys.LANGUAGE, languages.getFirst());
        } else if (!languages.isEmpty()) {
            aWriter.name(JsonKeys.LANGUAGE);
            aWriter.beginArray();

            for (final String language : languages) {
                aWriter.value(language);
            }

            aWriter.endArray();
        }

        if (aResource instanceof ImageContent image) {
            writeDimensions(aWriter, image.getWidth(), image.getHeight());
        } else if (aResource instanceof VideoContent video) {
            writeDimensions(aWriter, video.getWidth(), video.getHeight());
            writeDuration(aWriter, video.getDuration());
        } else if (aResource instanceof SoundContent sound) {
            writeDuration(aWriter, sound.getDuration());
        }
    }

    /**
     * Writes the dimensions that are set.
     *
     * @param aWriter The JSON writer
     * @param aWidth The width
     * @param aHeight The height
     */
    private static void writeDimensions(final JsonWriter aWriter, final int aWidth, final int aHeight) {
        if (aWidth > 0) {
            aWriter.name(JsonKeys.WIDTH);
            aWriter.value(aWidth);
        }

        if (aHeight > 0) {
            aWriter.name(JsonKeys.HEIGHT);
            aWriter.value(aHeight);
        }
    }

    /**
     * Writes the duration when it's set, using the float's shortest decimal form.
     *
     * @param aWriter The JSON writer
     * @param aDuration The duration in seconds
     */
    private static void writeDuration(final JsonWriter aWriter, final float aDuration) {
        if (aDuration > 0) {
            aWriter.name(JsonKeys.DURATION);
            aWriter.value(Double.parseDouble(Float.toString(aDuration)));
        }
    }

    /**
     * Writes the providers and services of a resource.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    private static void writeBridged(final Jsonb aJsonb, final JsonWriter aWriter,
      final AbstractResource<?> aResource) {
        writeList(aWriter, JsonKeys.PROVIDER, aResource.getProviders(), aJsonb.adapter(Provider.class));
        writeServices(aJsonb, aWriter, aResource);
    }

    /**
     * Writes the services of a resource (its {@code service} property), if there are any.
     *
     * @param aJsonb The avaje configuration whose service adapter is used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    static void writeServices(final Jsonb aJsonb, final JsonWriter aWriter, final AbstractResource<?> aResource) {
        writeList(aWriter, JsonKeys.SERVICE, aResource.getServices(), aJsonb.adapter(Service.class));
    }

    /**
     * Writes the annotation pages of a content resource, if there are any.
     *
     * @param aJsonb The avaje configuration whose adapters are used
     * @param aWriter The JSON writer
     * @param aResource The resource
     */
    @SuppressWarnings({JDK.UNCHECKED})
    private static void writeAnnotations(final Jsonb aJsonb, final JsonWriter aWriter,
      final AbstractResource<?> aResource) {
        if (aResource instanceof AbstractContentResource<?> content && !content.getAnnotations().isEmpty()) {
            final JsonAdapter<AnnotationPage> adapter = aJsonb.adapter(AnnotationPage.class);

            aWriter.name(JsonKeys.ANNOTATIONS);
            aWriter.beginArray();

            for (final AnnotationPage<?> page : content.getAnnotations()) {
                adapter.toJson(aWriter, page);
            }

            aWriter.endArray();
        }
    }

    /**
     * Writes a named list of values, if the list is not empty.
     *
     * @param <T> The type of value
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValues The values
     * @param aAdapter The adapter for each value
     */
    private static <T> void writeList(final JsonWriter aWriter, final String aName, final List<T> aValues,
      final JsonAdapter<T> aAdapter) {
        if (!aValues.isEmpty()) {
            aWriter.name(aName);
            aWriter.beginArray();
            aValues.forEach(value -> aAdapter.toJson(aWriter, value));
            aWriter.endArray();
        }
    }

    /**
     * Writes a named value using its adapter.
     *
     * @param <T> The type of value
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The value
     * @param aAdapter The adapter for the value
     */
    private static <T> void writeValue(final JsonWriter aWriter, final String aName, final T aValue,
      final JsonAdapter<T> aAdapter) {
        aWriter.name(aName);
        aAdapter.toJson(aWriter, aValue);
    }

    /**
     * Writes a named string value.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The string value
     */
    private static void writeString(final JsonWriter aWriter, final String aName, final String aValue) {
        aWriter.name(aName);
        aWriter.value(aValue);
    }
}
