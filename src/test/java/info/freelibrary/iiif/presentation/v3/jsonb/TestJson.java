package info.freelibrary.iiif.presentation.v3.jsonb;

import java.io.IOException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * A test-only JSON utility that uses a plain Jackson {@link ObjectMapper} for tree parsing.
 */
public final class TestJson {

    /** The plain object mapper. */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Prevents instantiation of this utility class.
     */
    private TestJson() {
        // This intentionally left empty
    }

    /**
     * Parses the supplied JSON string into a tree.
     *
     * @param aJson A JSON string
     * @return The parsed tree
     * @throws IOException If the JSON cannot be parsed
     */
    public static JsonNode readTree(final String aJson) throws IOException {
        return MAPPER.readTree(aJson);
    }
}
