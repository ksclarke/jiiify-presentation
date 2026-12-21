package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;

import java.io.IOException;

import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.Metadata;
import info.freelibrary.iiif.presentation.v3.properties.RequiredStatement;
import info.freelibrary.iiif.presentation.v3.properties.Summary;

import org.junit.Test;

/**
 * Tests the avaje internationalized property and label/value adapters.
 */
public class I18nAdapterTest {

    /** A label with two languages. */
    private static final String TWO_LANGUAGE_LABEL = "{\"en\":[\"Hello\"],\"fr\":[\"Bonjour\"]}";

    /** A label that contains HTML. */
    private static final String HTML_LABEL = "{\"en\":[\"<em>Hello</em>\"]}";

    /** A label whose language value is not an array. */
    private static final String NON_ARRAY_LABEL = "{\"en\":[\"Hello\"],\"de\":\"Hallo\"}";

    /** The expected output for the label that's missing its non-array language. */
    private static final String NON_ARRAY_EXPECTED = "{\"en\":[\"Hello\"]}"; // Also a label with its HTML stripped

    /** A metadata pair. */
    private static final String METADATA = "{\"label\":{\"en\":[\"Author\"]},\"value\":{\"en\":[\"Jane\"]}}";

    /** A required statement without a value. */
    private static final String REQUIRED_STATEMENT_NO_VALUE = "{\"label\":{\"en\":[\"Attribution\"]}}";

    /**
     * Checks that a label with several languages round-trips.
     *
     * @throws IOException If the test JSON cannot be read
     */
    @Test
    public void testLabelRoundTrip() throws IOException {
        final Label label = IIIFJsonb.standard().type(Label.class).fromJson(TWO_LANGUAGE_LABEL);

        assertEquals(TestJson.readTree(TWO_LANGUAGE_LABEL), TestJson.readTree(IIIFJsonb.standard().type(Label.class)
                .toJson(label)));
    }

    /**
     * Checks that labels strip HTML, while summaries keep it.
     *
     * @throws IOException If the test JSON cannot be read
     */
    @Test
    public void testLabelStripsHTMLAndSummaryKeepsIt() throws IOException {
        final Label label = IIIFJsonb.standard().type(Label.class).fromJson(HTML_LABEL);
        final Summary summary = IIIFJsonb.standard().type(Summary.class).fromJson(HTML_LABEL);

        assertEquals(TestJson.readTree(NON_ARRAY_EXPECTED),
                TestJson.readTree(IIIFJsonb.standard().type(Label.class).toJson(label)));
        assertEquals(TestJson.readTree(HTML_LABEL), TestJson.readTree(IIIFJsonb.standard().type(Summary.class)
                .toJson(summary)));
    }

    /**
     * Checks that a language whose value isn't an array is skipped.
     *
     * @throws IOException If the test JSON cannot be read
     */
    @Test
    public void testNonArrayLanguageIsSkipped() throws IOException {
        final Label label = IIIFJsonb.standard().type(Label.class).fromJson(NON_ARRAY_LABEL);

        assertEquals(TestJson.readTree(NON_ARRAY_EXPECTED), TestJson.readTree(IIIFJsonb.standard().type(Label.class)
                .toJson(label)));
    }

    /**
     * Checks that a metadata label and value pair round-trips.
     *
     * @throws IOException If the test JSON cannot be read
     */
    @Test
    public void testMetadataRoundTrip() throws IOException {
        final Metadata metadata = IIIFJsonb.standard().type(Metadata.class).fromJson(METADATA);

        assertEquals(TestJson.readTree(METADATA), TestJson.readTree(IIIFJsonb.standard().type(Metadata.class)
                .toJson(metadata)));
    }

    /**
     * Checks that a required statement without a value is rejected, because the public constructor requires one.
     *
     * @throws IOException If the test JSON cannot be read
     */
    @Test(expected = IllegalArgumentException.class)
    public void testRequiredStatementWithoutValueRejected() throws IOException {
        IIIFJsonb.standard().type(RequiredStatement.class).fromJson(REQUIRED_STATEMENT_NO_VALUE);
    }
}
