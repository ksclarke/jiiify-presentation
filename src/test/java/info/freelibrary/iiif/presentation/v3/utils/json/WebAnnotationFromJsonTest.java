
package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.annotation.AssessingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.BookmarkingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ClassifyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.CommentingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.DescribingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.EditingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.HighlightingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.IdentifyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.LinkingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ModeratingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.annotation.QuestioningAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.ReplyingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.TaggingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;

/**
 * Tests reading web annotations with avaje.
 */
public class WebAnnotationFromJsonTest {

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeAssessingAnnotation() {
        final AssessingAnnotation annotation = IIIFJsonb.standard().type(AssessingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "assessing",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some assessment of the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.ASSESSING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeBookmarkingAnnotation() {
        final BookmarkingAnnotation annotation = IIIFJsonb.standard().type(BookmarkingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "bookmarking",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some bookmark for the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.BOOKMARKING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeClassifyingAnnotation() {
        final ClassifyingAnnotation annotation = IIIFJsonb.standard().type(ClassifyingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "classifying",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some classification of the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.CLASSIFYING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeCommentingAnnotation() {
        final CommentingAnnotation annotation = IIIFJsonb.standard().type(CommentingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "commenting",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some comment on the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.COMMENTING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeDescribingAnnotation() {
        final DescribingAnnotation annotation = IIIFJsonb.standard().type(DescribingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "describing",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some description of the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.DESCRIBING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeEditingAnnotation() {
        final EditingAnnotation annotation = IIIFJsonb.standard().type(EditingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "editing",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some edit for the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.EDITING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeHighlightingAnnotation() {
        final HighlightingAnnotation annotation = IIIFJsonb.standard().type(HighlightingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "highlighting",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some highlight of the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.HIGHLIGHTING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeIdentifyingAnnotation() {
        final IdentifyingAnnotation annotation = IIIFJsonb.standard().type(IdentifyingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "identifying",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some identication of the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.IDENTIFYING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeLinkingAnnotation() {
        final LinkingAnnotation annotation = IIIFJsonb.standard().type(LinkingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "linking",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some link for the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.LINKING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeModeratingAnnotation() {
        final ModeratingAnnotation annotation = IIIFJsonb.standard().type(ModeratingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "moderating",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some moderation for the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.MODERATING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeQuestioningAnnotation() {
        final QuestioningAnnotation annotation = IIIFJsonb.standard().type(QuestioningAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "questioning",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some question about the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.QUESTIONING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeReplyingAnnotation() {
        final ReplyingAnnotation annotation = IIIFJsonb.standard().type(ReplyingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "replying",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some reply about the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.REPLYING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeTaggingAnnotation() {
        final TaggingAnnotation annotation = IIIFJsonb.standard().type(TaggingAnnotation.class).fromJson("""
            {
                "id": "https://example.org/asdf/anno-1",
                "type": "Annotation",
                "motivation": "tagging",
                "body": {
                    "type": "TextualBody",
                    "language": "en",
                    "format": "text/plain",
                    "value": "Some tag for the canvas"
                },
                "target": "https://example.org/asdf/canvas-1"
            }
            """);

        assertTrue(Purpose.TAGGING.isSameAs(annotation.getMotivation().orElseThrow()));
    }

    /**
     * Tests reading the annotation with avaje.
     */
    @Test
    public void testDeserializeWebAnnotation() {
        final WebAnnotation annotation = IIIFJsonb.standard().type(WebAnnotation.class).fromJson("""
            {
                "@context": "http://www.w3.org/ns/anno.jsonld",
                "id": "http://example.org/anno9",
                "type":"Annotation",
                "body": {
                    "type" : "TextualBody",
                    "value" : "<p>Comment text</p>",
                    "format" : "text/html",
                    "language" : "en"
                },
                "target": "http://example.org/photo1"
            }
            """);

        assertTrue(annotation.getMotivation().isEmpty());
    }

}
