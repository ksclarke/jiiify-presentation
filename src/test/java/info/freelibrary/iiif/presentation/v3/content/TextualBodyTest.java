
package info.freelibrary.iiif.presentation.v3.content;

import static info.freelibrary.iiif.presentation.v3.utils.TestUtils.assertOptEquals;
import static info.freelibrary.util.Constants.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.id.SkolemIriFactory;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;
import info.freelibrary.util.StringUtils;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * Tests of TextualBody.
 */
public class TextualBodyTest {

    /** The name of the test. */
    @Rule
    public final TestName myTestName = new TestName();

    /**
     * Tests setting and getting the TextualBody's MediaType.
     */
    @Test
    public final void testGetFormat() {
        assertEquals(MediaType.TEXT_HTML, new TextualBody().setFormat(MediaType.TEXT_HTML).getFormat().get());
    }

    /**
     * Tests setting and getting IDs.
     */
    @Test
    public final void testGetSetID() {
        final String id = UUID.randomUUID().toString();
        assertEquals(id, new TextualBody().setID(id).getID());
    }

    /**
     * Tests getting the type of the TextualBody.
     */
    @Test
    public final void testGetType() {
        assertEquals(ResourceTypes.TEXTUAL_BODY, new TextualBody().getType().get());
    }

    /**
     * Tests an ID that has been serialized only on this TextualBody.
     */
    @Test
    public final void testSerializedID() {
        final TextualBody textualBody = new TextualBody(SkolemIriFactory.getFactory()).serializeID(true);
        assertNotEquals(null, textualBody.getID());
    }

    /**
     * Tests setting and getting the TextualBody's language.
     */
    @Test
    public final void testSetGetLanguage() {
        final String language = "fr";
        assertOptEquals(language, new TextualBody().setLanguage(language).getLanguage());
    }

    /**
     * Tests setting and getting the TextualBody's text value.
     */
    @Test
    public final void testSetGetValue() {
        final String value = "this is my value";
        assertEquals(value, new TextualBody().setValue(value).getValue());
    }

    /**
     * Tests the default TextualBody constructor.
     */
    @Test
    public final void testTextualBody() {
        assertEquals(EMPTY, new TextualBody().getID());
    }

    /**
     * Tests the TextualBody constructor after IDs have been set as serializable in <code>SkolemiIriFactory</code>.
     */
    @Test
    public final void testTextualBodyNotSerializingID() {
        final SkolemIriFactory idFactory = SkolemIriFactory.getFactory().createSerializableIDs(true);
        assertNotEquals(null, new TextualBody(idFactory).getID());
    }

    /**
     * Tests the {@code TextualBody#toString()}.
     */
    @Test
    public final void testToString() throws IOException {
        final String id = UUID.randomUUID().toString();
        final File json = new File("src/test/resources/json/textual-body.json");
        final TextualBody body = new TextualBody().setID(id).setFormat(MediaType.TEXT_PLAIN);
        final String expected = StringUtils.format(StringUtils.read(json), id);

        body.setLanguage("en").setPurpose(Purpose.DESCRIBING).setValue("This is a description.");
        TestUtils.assertEquals(myTestName, expected, body.toString());
    }

    /**
     * Tests that IDs are not serializable unless they've been set that way.
     */
    @Test
    public final void testUnserializeID() {
        final TextualBody textualBody = new TextualBody(SkolemIriFactory.getFactory()).serializeID(false);
        assertEquals(EMPTY, textualBody.getID());
    }
}
