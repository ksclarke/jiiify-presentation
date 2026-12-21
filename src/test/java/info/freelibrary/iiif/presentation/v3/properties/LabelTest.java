
package info.freelibrary.iiif.presentation.v3.properties;

import info.freelibrary.iiif.presentation.v3.AbstractTest;
import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.json.Json;
import info.freelibrary.json.JsonValue;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

import java.io.IOException;

/**
 * Tests a label.
 */
public class LabelTest extends AbstractTest {

    /** The logger for the Label tests. */
    private static final Logger LOGGER = LoggerFactory.getLogger(LabelTest.class, MessageCodes.BUNDLE);

    /** A test ID. */
    private static final String AAAA = "https://aaaa";

    /** A test language code. */
    private static final String ENG = "eng";

    /** A test value. */
    private static final String NONE = "none";

    /** The test manifest. */
    private Manifest myManifest;

    /** Sets up the testing environment. */
    @Before
    public void setUp() {
        myManifest = new Manifest(AAAA, new Label("bbbb"));
    }

    /**
     * Tests setting a single label.
     */
    @Test
    public void testSingleLabel() throws IOException {
        final String labelText = myLoremIpsum.getWords(3, 6);

        myManifest.setLabel(new Label(labelText));

        assertEquals(expectedManifest(labelText), Json.parse(IIIFJsonb.standard().toJson(myManifest)));
    }

    /**
     * Tests constructing a label.
     */
    @Test
    public void testSingleLabelObj() throws IOException {
        final String labelText = myLoremIpsum.getWords(3, 6);

        assertEquals(expectedManifest(labelText),
                Json.parse(IIIFJsonb.standard().toJson(myManifest.setLabel(new Label(labelText)))));
    }

    /**
     * Tests constructing a label.
     */
    @Test
    public void testValueConstructor() {
        final String labelText = myLoremIpsum.getWords(3, 6);
        final Label label = new Label(new I18n(ENG, labelText));

        label.getFirstValue().ifPresentOrElse(value -> assertEquals(labelText, value), () -> {
            throw new AssertionError(LOGGER.getMessage(MessageCodes.JPA_161, Label.class.getSimpleName()));
        });
    }

    /**
     * Builds the JSON expected for the test manifest with the supplied label.
     *
     * @param aLabelText The text of the manifest's label
     * @return The expected manifest JSON
     */
    private static JsonValue expectedManifest(final String aLabelText) {
        return Json.object().add(JsonKeys.CONTEXT, "http://iiif.io/api/presentation/3/context.json")
                .add(JsonKeys.ID, AAAA).add(JsonKeys.TYPE, ResourceTypes.MANIFEST)
                .add(JsonKeys.LABEL, Json.object().add(NONE, Json.array(aLabelText)));
    }
}
