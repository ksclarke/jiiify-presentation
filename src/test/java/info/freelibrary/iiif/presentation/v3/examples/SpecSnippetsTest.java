
package info.freelibrary.iiif.presentation.v3.examples;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertEquals;
import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.format;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.cookbooks.AbstractCookbookTest;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.util.StringUtils;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;

/**
 * Tests built around examples/snippets in the v3 presentation specification.
 */
public class SpecSnippetsTest extends AbstractCookbookTest {

    /** A pattern from which to pull manifest from the test resources directory. */
    private static final String MANIFEST_PATTERN = "src/test/resources/examples/{}.json";

    /** The active test's name. */
    @Rule
    public TestName myTestName = new TestName();

    /**
     * Tests the example manifest from the specification (cf.
     * https://iiif.io/api/presentation/3.0/#b-example-manifest-response)
     *
     * @throws IOException If there is trouble reading the manifest file
     */
    @Test
    public final void testSpecExample() throws IOException {
        final String expected = getExpected("spec-example");
        final String found = IIIFJsonb.standard().type(Manifest.class).fromJson(expected).toString();

        assertEquals(myTestName, format(expected), format(found));
    }

    /**
     * Gets a cookbook manifest as a string.
     *
     * @param aManifestName A manifest file name
     * @return A JSON serialization of a manifest
     * @throws IOException If there is trouble reading the manifest file
     */
    @Override
    protected String getExpected(final String aManifestName) throws IOException {
        return updateDuration(TestUtils.read(new File(StringUtils.format(MANIFEST_PATTERN, aManifestName))));
    }

}
