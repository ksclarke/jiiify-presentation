package info.freelibrary.iiif.presentation.v3.jsonb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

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
import info.freelibrary.iiif.presentation.v3.annotation.QuestioningAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ReplyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.TaggingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.utils.JSON;

import java.util.List;

import org.junit.Test;

/**
 * Tests {@link SubtypeAdapterFactory}.
 */
public class SubtypeAdapterFactoryTest {

    /** A content state annotation, as in cookbook recipe 0540. */
    private static final String CONTENT_STATE = """
            {
              "@context": "http://iiif.io/api/presentation/3/context.json",
              "id": "https://example.org/annotation/1",
              "type": "Annotation",
              "motivation": ["contentState"],
              "target": [
                { "id": "https://example.org/canvas/1", "type": "Canvas" }
              ]
            }
            """;

    /**
     * Checks that every concrete annotation class and SpecificResource resolves to an adapter.
     */
    @Test
    public void testSubtypesResolve() {
        final List<Class<?>> types = List.of(WebAnnotation.class, AssessingAnnotation.class,
                BookmarkingAnnotation.class, ClassifyingAnnotation.class, CommentingAnnotation.class,
                ContentStateAnnotation.class, DescribingAnnotation.class, EditingAnnotation.class,
                HighlightingAnnotation.class, IdentifyingAnnotation.class, LinkingAnnotation.class,
                ModeratingAnnotation.class, QuestioningAnnotation.class, ReplyingAnnotation.class,
                TaggingAnnotation.class, PaintingAnnotation.class, SupplementingAnnotation.class,
                SpecificResource.class);

        for (final Class<?> type : types) {
            assertNotNull(type.getSimpleName(), IIIFJsonb.standard().adapter(type));
            assertNotNull(type.getSimpleName(), IIIFJsonb.uriLinks().adapter(type));
        }
    }

    /**
     * Checks that a content state annotation reads and writes through its own class.
     *
     * @throws Exception If the test JSON cannot be parsed
     */
    @Test
    public void testContentStateRoundTrip() throws Exception {
        final ContentStateAnnotation annotation =
                IIIFJsonb.standard().type(ContentStateAnnotation.class).fromJson(CONTENT_STATE);
        final String json = IIIFJsonb.standard().type(ContentStateAnnotation.class).toJson(annotation);

        assertSame(ContentStateAnnotation.class, annotation.getClass());
        assertEquals(JSON.readTree(json), JSON.readTree(annotation.toString()));
        assertTrue(json.contains("contentState"));
    }

    /**
     * Checks that reading JSON for a different annotation class through a subclass type fails.
     */
    @Test
    public void testMismatchedSubtypeFails() {
        assertThrows(IllegalArgumentException.class,
                () -> IIIFJsonb.standard().type(CommentingAnnotation.class).fromJson(CONTENT_STATE));
    }

    /**
     * Checks that the base annotation type still uses its own adapter.
     */
    @Test
    public void testBaseTypeUnchanged() {
        final Annotation<?> annotation = IIIFJsonb.standard().type(Annotation.class).fromJson(CONTENT_STATE);

        assertSame(ContentStateAnnotation.class, annotation.getClass());
    }
}
