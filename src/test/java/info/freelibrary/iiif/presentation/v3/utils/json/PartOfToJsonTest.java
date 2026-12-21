
package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;

import java.io.IOException;

import org.junit.Test;

import info.freelibrary.util.StringUtils;

import info.freelibrary.iiif.presentation.v3.Manifest;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.properties.I18n;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import info.freelibrary.json.Json;
import info.freelibrary.json.JsonObject;
import io.avaje.json.JsonException;

/**
 * Tests writing a partOf with avaje.
 */
public class PartOfToJsonTest {

    /** A test ID. */
    private static final String ID = "https://iiif.io/api/cookbook/recipe/0001-mvm-image/manifest.json";

    /** A test label. */
    private static final Label LABEL = new Label("This is a manifest label");

    /**
     * Tests serializing a PartOf that has an embedded resource.
     *
     * @throws IOException If there is trouble reading or writing during serialization
     */
    @Test
    public void testSerializePartOfWithEmbeddedResource() throws IOException {
        final String found = IIIFJsonb.standard().toJson(new PartOf(new Manifest(ID, LABEL)));
        final JsonObject object = Json.object().add(JsonKeys.ID, ID).add(JsonKeys.TYPE, ResourceTypes.MANIFEST);
        final JsonObject label = Json.object().add(I18n.DEFAULT_LANG, Json.array(LABEL.getFirstValue().get()));
        assertEquals(object.add(JsonKeys.LABEL, label), Json.parse(found));
    }

    /**
     * Tests serializing a PartOf has a referenced resource.
     *
     * @throws IOException If there is trouble reading or writing during serialization
     */
    @Test
    public void testSerializePartOfWithoutEmbeddedResource() throws IOException {
        final String found = IIIFJsonb.standard().toJson(new PartOf(ID, ResourceTypes.MANIFEST));
        final String expected = StringUtils.format("{\"id\":\"{}\",\"type\":\"{}\"}", ID, ResourceTypes.MANIFEST);

        assertEquals(expected, found);
    }

    /**
     * Tests that writing a partOf that's lacking a resource type fails. avaje wraps the adapter's exception.
     *
     * @throws IOException If there is trouble reading or writing during serialization
     */
    @Test(expected = JsonException.class)
    public void testSerializePartOfWithoutTypeThrowsException() throws IOException {
        IIIFJsonb.standard().toJson(new PartOf(ID, null));
    }
}
