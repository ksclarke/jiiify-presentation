package info.freelibrary.iiif.presentation.v3.jsonb;

import io.avaje.jsonb.Jsonb;
import io.avaje.jsonb.Types;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation.Stylesheet;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.content.DatasetContent;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.content.ModelContent;
import info.freelibrary.iiif.presentation.v3.content.SoundContent;
import info.freelibrary.iiif.presentation.v3.content.TextContent;
import info.freelibrary.iiif.presentation.v3.content.VideoContent;
import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.properties.Provider;
import info.freelibrary.iiif.presentation.v3.properties.Rendering;
import info.freelibrary.iiif.presentation.v3.properties.RequiredStatement;
import info.freelibrary.iiif.presentation.v3.properties.SeeAlso;
import info.freelibrary.iiif.presentation.v3.properties.Summary;
import info.freelibrary.iiif.presentation.v3.properties.TextGranularity;
import info.freelibrary.iiif.presentation.v3.properties.Value;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;

/**
 * Creates avaje-jsonb configurations for the spike.
 */
public final class IIIFJsonb {

    /** A configuration that writes reference links as objects. */
    private static final Jsonb STANDARD_JSONB = create(false);

    /** A configuration that writes reference links as URI strings. */
    private static final Jsonb URI_LINKS_JSONB = create(true);

    /**
     * Creates a new JSONB configuration holder.
     */
    private IIIFJsonb() {
        // This intentionally left empty
    }

    /**
     * Gets a JSONB instance that writes references as objects.
     *
     * @return A JSONB instance
     */
    public static Jsonb standard() {
        return STANDARD_JSONB;
    }

    /**
     * Gets a JSONB instance that writes eligible references as URI strings.
     *
     * @return A JSONB instance
     */
    public static Jsonb uriLinks() {
        return URI_LINKS_JSONB;
    }

    /**
     * Builds a configuration with the requested reference-link behavior.
     *
     * @param aUseURIs Whether eligible references should be written as URI strings
     * @return A configured JSONB instance
     */
    private static Jsonb create(final boolean aUseURIs) {
        return Jsonb.builder().serializeEmpty(false)
                .add(PartOf.class, new PartOfAdapter(aUseURIs))
                .add(Target.class, jsonb -> new TargetAdapter(jsonb))
                .add(Annotation.class, jsonb -> new AnnotationAdapter(jsonb))
                .add(AnnotationPage.class, jsonb -> new AnnotationPageAdapter(jsonb, aUseURIs))
                .add(Canvas.class, jsonb -> new CanvasAdapter<>(jsonb, Canvas::new))
                .add(PlaceholderCanvas.class, jsonb -> new CanvasAdapter<>(jsonb, PlaceholderCanvas::new))
                .add(AccompanyingCanvas.class, jsonb -> new CanvasAdapter<>(jsonb, AccompanyingCanvas::new))
                .add(MediaType.class, jsonb -> new MediaTypeAdapter(jsonb))
                .add(Types.listOf(String.class), jsonb -> new LenientStringListAdapter(jsonb))
                .add(Label.class, jsonb -> new I18nAdapter<>(i18ns -> new Label(i18ns), Label::getI18ns))
                .add(Summary.class, jsonb -> new I18nAdapter<>(i18ns -> new Summary(i18ns), Summary::getI18ns))
                .add(Value.class, jsonb -> new I18nAdapter<>(i18ns -> new Value(i18ns), Value::getI18ns))
                .add(Metadata.class, jsonb -> new LabelValueAdapter<>(jsonb, Metadata::new))
                .add(RequiredStatement.class, jsonb -> new LabelValueAdapter<>(jsonb, RequiredStatement::new))
                .add(Homepage.class, jsonb -> new HomepageAdapter(jsonb))
                .add(SeeAlso.class, jsonb -> new SeeAlsoAdapter(jsonb))
                .add(Provider.class, jsonb -> new ProviderAdapter(jsonb))
                .add(Service.class, jsonb -> new ServiceAdapter())
                .add(Selector.class, jsonb -> new SelectorAdapter())
                .add(Stylesheet.class, jsonb -> new StylesheetAdapter())
                .add(TextGranularity.class, jsonb -> new TextGranularityAdapter())
                .add(Rendering.class, jsonb -> new RenderingAdapter(jsonb))
                .add(ImageContent.class, jsonb -> new ContentResourceAdapter<>(ImageContent.class))
                .add(VideoContent.class, jsonb -> new ContentResourceAdapter<>(VideoContent.class))
                .add(SoundContent.class, jsonb -> new ContentResourceAdapter<>(SoundContent.class))
                .add(TextContent.class, jsonb -> new ContentResourceAdapter<>(TextContent.class))
                .add(DatasetContent.class, jsonb -> new ContentResourceAdapter<>(DatasetContent.class))
                .add(ModelContent.class, jsonb -> new ContentResourceAdapter<>(ModelContent.class))
                .build();
    }
}
