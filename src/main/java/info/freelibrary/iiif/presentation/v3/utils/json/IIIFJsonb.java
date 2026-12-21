package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.AccompanyingCanvas;
import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.Canvas;
import info.freelibrary.iiif.presentation.v3.PlaceholderCanvas;
import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation.Stylesheet;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.properties.Homepage;
import info.freelibrary.iiif.presentation.v3.properties.I18n;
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
import io.avaje.json.stream.BufferRecycleStrategy;
import io.avaje.jsonb.Jsonb;
import io.avaje.jsonb.Types;

import java.util.List;

/**
 * Creates avaje-jsonb configurations for the spike.
 */
public final class IIIFJsonb {

    /**
     * The environment variable that, when set to {@code true}, makes {@code toString()} write eligible references as
     * URI strings instead of objects.
     */
    public static final String URI_LINKS = "IIIF_URI_REFS";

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
     * Gets the JSONB instance selected by the {@link #URI_LINKS} environment variable: {@link #uriLinks()} if it's set
     * to {@code true}; else, {@link #standard()}.
     *
     * @return A JSONB instance
     */
    public static Jsonb fromEnvironment() {
        return Boolean.parseBoolean(System.getenv(URI_LINKS)) ? URI_LINKS_JSONB : STANDARD_JSONB;
    }

    /**
     * Builds a configuration with the requested reference-link behavior. The lock-free buffer strategy gives each
     * parse its own parser, so an adapter can start a nested parse while an outer reader is still open.
     *
     * @param aUseURIsFlag Whether eligible references should be written as URI strings
     * @return A configured JSONB instance
     */
    private static Jsonb create(final boolean aUseURIsFlag) {
        final Jsonb.Builder builder = Jsonb.builder().serializeEmpty(false)
          .bufferRecycling(BufferRecycleStrategy.LOCK_FREE)
          .add(PartOf.class, jsonb -> new PartOfAdapter(jsonb, aUseURIsFlag))
          .add(Target.class, TargetAdapter::new)
          .add(Annotation.class, AnnotationAdapter::new)
          .add(AnnotationPage.class, jsonb -> new AnnotationPageAdapter(jsonb, aUseURIsFlag))
          .add(Canvas.class, jsonb -> new CanvasAdapter<>(jsonb, Canvas::new))
          .add(PlaceholderCanvas.class, jsonb -> new CanvasAdapter<>(jsonb, PlaceholderCanvas::new))
          .add(AccompanyingCanvas.class, jsonb -> new CanvasAdapter<>(jsonb, AccompanyingCanvas::new))
          .add(MediaType.class, MediaTypeAdapter::new)
          .add(Types.listOf(String.class), LenientStringListAdapter::new)
          .add(I18n.class, jsonb -> new I18nAdapter<>(i18ns ->
            i18ns.isEmpty() ? null : i18ns.getFirst(), i18n -> i18n != null ? List.of(i18n) : null)
          )
          .add(Label.class, jsonb -> new I18nAdapter<>(Label::new, Label::getI18ns))
          .add(Summary.class, jsonb -> new I18nAdapter<>(Summary::new, Summary::getI18ns))
          .add(Value.class, jsonb -> new I18nAdapter<>(Value::new, Value::getI18ns))
          .add(Metadata.class, jsonb -> new LabelValueAdapter<>(jsonb, Metadata::new))
          .add(RequiredStatement.class, jsonb -> new LabelValueAdapter<>(jsonb, RequiredStatement::new))
          .add(Homepage.class, HomepageAdapter::new)
          .add(SeeAlso.class, SeeAlsoAdapter::new)
          .add(Provider.class, ProviderAdapter::new)
          .add(Service.class, jsonb -> new ServiceAdapter())
          .add(Selector.class, jsonb -> new SelectorAdapter())
          .add(Stylesheet.class, jsonb -> new StylesheetAdapter())
          .add(TextGranularity.class, jsonb -> new TextGranularityAdapter())
          .add(Rendering.class, RenderingAdapter::new);

        NestedValueAdapters.register(builder);
        ContentResourceAdapter.register(builder);
        ManifestAdapter.register(builder);
        CollectionAdapter.register(builder, aUseURIsFlag);

        // Added last so the exact-type registrations above are found first; covers subclasses of registered types
        return builder.add(new SubtypeAdapterFactory()).add(new LabeledEnumAdapterFactory()).build();
    }
}
