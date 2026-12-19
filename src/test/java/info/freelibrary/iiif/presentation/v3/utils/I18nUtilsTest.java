
package info.freelibrary.iiif.presentation.v3.utils;

import static org.junit.Assert.*;

import org.junit.Test;

import info.freelibrary.iiif.presentation.v3.properties.I18n;

/**
 * Tests for the I18nUtils class.
 */
public class I18nUtilsTest {

    /** The text left after stripping script tags from a title. */
    private static final String TITLE = "Title";

    /** The text left after stripping an image from the middle of a sentence. */
    private static final String SEE_HERE = "See here";

    /**
     * Tests stripping the form and input tags.
     */
    @Test
    public final void testCleanHtmlFormTag() {
        final String html = "<p>form text<form><input type='text' name='fname'/></form></p>";
        assertEquals("<p>form text</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Tests stripping the object tag.
     */
    @Test
    public final void testCleanHtmlObjectTag() {
        final String html = "<p>some object<object width='400' height='400' data='helloworld.swf'></object></p>";
        assertEquals("<p>some object</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Tests stripping the script tag.
     */
    @Test
    public final void testCleanHtmlScriptTag() {
        final String html = "<p>some <script>alert('Hello');</script>text</p>";
        assertEquals("<p>some text</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Tests stripping the style tag.
     */
    @Test
    public final void testCleanHtmlStyleTag() {
        final String html = "<p><style>h1 {color:red;}</style>some style</p>";
        assertEquals("<p>some style</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Tests stripping XML CDATA.
     */
    @Test
    public final void testCleanHtmlXmlCDATA() {
        final String html = "<p>some CDATA<![CDATA[<div>TEXT!</div>]]></p>";
        assertEquals("<p>some CDATA</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Tests stripping XML comments.
     */
    @Test
    public final void testCleanHtmlXmlComments() {
        final String html = "<p>some comment<!-- Hello world! --></p>";
        assertEquals("<p>some comment</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Tests stripping XML processing instructions.
     */
    @Test
    public final void testCleanHtmlXmlPIs() {
        final String html = "<p>some PI<?xml-stylesheet href='tutorialspointstyle.css' type='text/css'?></p>";
        assertEquals("<p>some PI</p>", I18nUtils.cleanHTML(html));
    }

    /**
     * Test cleaning HTML with less than and greater than signs.
     */
    @Test
    public final void testCleaningHtmlWithInput() {
        assertEquals("<p>If D&lt;B then C&gt;A</p>", I18nUtils.cleanHTML("<p>If D<B <input/>then C>A</p>"));
    }

    /**
     * Test cleaning HTML with less than and greater than signs should encode the &lt; and &gt;.
     */
    @Test
    public final void testCleaningHtmlWithLtGt() {
        assertEquals("<p>If Q&lt;B then C&gt;A</p>", I18nUtils.cleanHTML("<p>If Q<B then C>A</p>"));
    }

    /**
     * Test cleaning text with less than and greater than signs.
     */
    @Test
    public final void testCleaningWithLtGt() {
        final String text = "If E<B then C>A";
        assertEquals(text, I18nUtils.cleanHTML(text));
    }

    /**
     * Tests that cleaning keeps an image with quoted attributes in a self-closing tag.
     */
    @Test
    public final void testCleaningImageWithQuotedAttributes() {
        final String html = "<p><img src=\"https://example.org/a.jpg\" alt=\"A\" /></p>";
        assertEquals(html, I18nUtils.cleanHTML(html));
    }

    /**
     * Tests that cleaning removes an unquoted event handler from an image in the middle of a value.
     */
    @Test
    public final void testCleaningMidValueEventHandler() {
        assertEquals("<p>See <img src=\"x\" /> here</p>",
                I18nUtils.cleanHTML("<p>See <img src=x onerror=alert(1)> here</p>"));
    }

    /**
     * Tests for the presence of a generic start tag.
     */
    @Test
    public final void testForAnyTag() {
        assertTrue(I18nUtils.hasHTML("<asdf>"));
    }

    /**
     * Tests for the presence of a weirdly spaced empty tag.
     */
    @Test
    public final void testForAnyTagDoubleSpaced() {
        assertTrue(I18nUtils.hasHTML("<asdf / >"));
    }

    /**
     * Tests for the presence of a non-spaced empty tag.
     */
    @Test
    public final void testForAnyTagNoSpace() {
        assertTrue(I18nUtils.hasHTML("<asdf/>"));
    }

    /**
     * Tests for the presence of a spaced empty tag.
     */
    @Test
    public final void testForAnyTagSpaced() {
        assertTrue(I18nUtils.hasHTML("<asdf />"));
    }

    /**
     * Tests whether bad HTML is recognized. The spec says there must be a root level element that conforms to XML's
     * well-formedness rules.
     */
    @Test
    public final void testHasBadHTMLBecauseMissingTag() {
        assertFalse(I18nUtils.isHtmlFragment("<p>asdf"));
    }

    /**
     * Tests whether bad HTML is recognized. The spec says there can't be whitespace on the outside of the root level
     * element.
     */
    @Test
    public final void testHasBadHTMLBecauseSpace() {
        assertFalse(I18nUtils.isHtmlFragment("<p>asdf</p> "));
    }

    /**
     * Tests that the HTML check works.
     */
    @Test
    public final void testHasHTML() {
        assertTrue(I18nUtils.isHtmlFragment("<p>asdf<br/>test</p>"));
    }

    /**
     * Tests image src and alt attributes.
     */
    @Test
    public final void testImageSrcAlt() {
        final String html = "<span>See <a href=\"http://example.org\">test</a></span>";
        assertEquals(html, I18nUtils.cleanHTML(html));
    }

    /**
     * Tests a href attribute.
     */
    @Test
    public final void testLinkHref() {
        final String html = "<a href=\"http://example.org\">test</a>";
        assertEquals(html, I18nUtils.cleanHTML(html));
    }

    /**
     * Tests that a double-encoded script tag doesn't come back as markup after its entities are unescaped.
     */
    @Test
    public final void testStrippingDoubleEncodedScript() {
        assertEquals(TITLE, I18nUtils.stripHTML("Title &amp;lt;script&amp;gt;alert(1)&amp;lt;/script&amp;gt;"));
    }

    /**
     * Tests that an encoded script tag doesn't come back as markup after its entities are unescaped.
     */
    @Test
    public final void testStrippingEncodedScript() {
        assertEquals(TITLE, I18nUtils.stripHTML("Title &lt;script&gt;alert(1)&lt;/script&gt;"));
    }

    /**
     * Tests stripping HTML tags from supplied text.
     */
    @Test
    public final void testStrippingHTML() {
        assertEquals("html to strip", I18nUtils.stripHTML("<p>html to strip</p>"));
    }

    /**
     * Test stripping HTML with less than and greater than signs.
     */
    @Test
    public final void testStrippingHtmlWithLtGt() {
        assertEquals("If A<B then B>A", I18nUtils.stripHTML("<p>If A<B then B>A</p>"));
    }

    /**
     * Tests stripping HTML from multiple internationalizations.
     */
    @Test
    public final void testStrippingI18ns() {
        final I18n[] cleanI18ns = new I18n[] { new I18n(I18n.DEFAULT_LANG, "something"),
            new I18n(I18n.DEFAULT_LANG, "everything iseverything"), new I18n(I18n.DEFAULT_LANG, "") };
        final I18n[] results = I18nUtils.stripHTML(new I18n(I18n.DEFAULT_LANG, "<p>something</p>"),
                new I18n(I18n.DEFAULT_LANG, "</p>everything is<br/>everything"),
                new I18n(I18n.DEFAULT_LANG, "<form></form>"));

        assertEquals(cleanI18ns.length, results.length);

        for (int index = 0; index < cleanI18ns.length; index++) {
            assertEquals(cleanI18ns[index].toString(), results[index].toString());
        }
    }

    /**
     * Tests that an image with an unquoted event handler isn't passed through as HTML.
     */
    @Test
    public final void testStrippingImgEventHandler() {
        assertEquals("", I18nUtils.stripHTML("<p><img src=x onerror=alert(1)></p>"));
    }

    /**
     * Tests that a value IIIF clients would read as HTML is stripped as HTML.
     */
    @Test
    public final void testStrippingStandaloneTagLikeText() {
        assertEquals("", I18nUtils.stripHTML("<B then B>"));
    }

    /**
     * Tests that an encoded image with an unquoted event handler in the middle of a value is stripped.
     */
    @Test
    public final void testStrippingMidValueEncodedEventHandler() {
        assertEquals(SEE_HERE, I18nUtils.stripHTML("See &lt;img src=x onerror=alert(1)&gt; here"));
    }

    /**
     * Tests that an image with an unquoted event handler in the middle of a value is stripped.
     */
    @Test
    public final void testStrippingMidValueEventHandler() {
        assertEquals(SEE_HERE, I18nUtils.stripHTML("See <img src=x onerror=alert(1)> here"));
    }

    /**
     * Tests that an SVG with an unquoted event handler isn't passed through as HTML.
     */
    @Test
    public final void testStrippingSvgEventHandler() {
        assertEquals("", I18nUtils.stripHTML("<b><svg onload=alert(document.domain)></b>"));
    }

    /**
     * Tests that bracketed text with an equals sign is treated as markup, which is the cost of catching unquoted
     * attributes.
     */
    @Test
    public final void testStrippingTextWithEqualsInBrackets() {
        assertEquals("if x0", I18nUtils.stripHTML("if x<y and y=z>0"));
    }

    /**
     * Tests that an equals sign between spaced-out brackets is left as text.
     */
    @Test
    public final void testStrippingTextWithSpacedBrackets() {
        final String text = "a < b = c > d";
        assertEquals(text, I18nUtils.stripHTML(text));
    }

    /**
     * Test stripping text with less than and greater than signs.
     */
    @Test
    public final void testStrippingWithLtGt() {
        final String text = "If Z<B then C>A";
        assertEquals(text, I18nUtils.stripHTML(text));
    }
}
