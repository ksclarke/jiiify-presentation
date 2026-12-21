package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import info.freelibrary.iiif.presentation.v3.Annotation;
import info.freelibrary.iiif.presentation.v3.annotation.AssessingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.BookmarkingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ClassifyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.CommentingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ContentStateAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.DescribingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.EditingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.HighlightingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.IdentifyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.LinkingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ModeratingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.annotation.QuestioningAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ReplyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.TaggingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Target;

/**
 * Maps each annotation purpose to the annotation class that carries it.
 */
final class AnnotationClasses {

    /** The annotation constructors, keyed by purpose. */
    private static final Map<Purpose, BiFunction<String, List<Target>, Annotation<?>>> CONSTRUCTORS = Map.ofEntries(
            Map.entry(Purpose.PAINTING, PaintingAnnotation::new),
            Map.entry(Purpose.SUPPLEMENTING, SupplementingAnnotation::new),
            Map.entry(Purpose.ASSESSING, AssessingAnnotation::new),
            Map.entry(Purpose.BOOKMARKING, BookmarkingAnnotation::new),
            Map.entry(Purpose.CLASSIFYING, ClassifyingAnnotation::new),
            Map.entry(Purpose.COMMENTING, CommentingAnnotation::new),
            Map.entry(Purpose.CONTENT_STATE, ContentStateAnnotation::new),
            Map.entry(Purpose.DESCRIBING, DescribingAnnotation::new),
            Map.entry(Purpose.EDITING, EditingAnnotation::new),
            Map.entry(Purpose.HIGHLIGHTING, HighlightingAnnotation::new),
            Map.entry(Purpose.IDENTIFYING, IdentifyingAnnotation::new),
            Map.entry(Purpose.LINKING, LinkingAnnotation::new),
            Map.entry(Purpose.MODERATING, ModeratingAnnotation::new),
            Map.entry(Purpose.QUESTIONING, QuestioningAnnotation::new),
            Map.entry(Purpose.REPLYING, ReplyingAnnotation::new),
            Map.entry(Purpose.TAGGING, TaggingAnnotation::new));

    /**
     * Prevents instantiation of this lookup.
     */
    private AnnotationClasses() {
        // This intentionally left empty
    }

    /**
     * Creates an empty annotation of the class that carries a purpose.
     *
     * @param aPurpose The annotation's purpose
     * @param aID The annotation's ID
     * @param aTargets The annotation's targets
     * @return A new annotation
     */
    static Annotation<?> create(final Purpose aPurpose, final String aID, final List<Target> aTargets) {
        return CONSTRUCTORS.get(aPurpose).apply(aID, aTargets);
    }
}
