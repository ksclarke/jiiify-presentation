package info.freelibrary.iiif.presentation.v3.jsonb;

import static info.freelibrary.util.Constants.EMPTY;
import static info.freelibrary.util.Constants.SINGLE_INSTANCE;

import java.util.Optional;

import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Constants;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * A JSONB adapter for {@code MediaType} values, which are written as their string form.
 */
public final class MediaTypeAdapter implements JsonAdapter<MediaType> {

    /** Logger for this adapter. */
    private static final Logger LOGGER = LoggerFactory.getLogger(MediaTypeAdapter.class, MessageCodes.BUNDLE);

    /**
     * Creates a media type adapter.
     *
     * @param aJsonb An avaje JSON builder
     */
    public MediaTypeAdapter(final Jsonb aJsonb) {
        // Nothing to configure; the adapter only reads and writes strings
    }

    @Override
    public MediaType fromJson(final JsonReader aReader) {
        return parse(aReader.readString());
    }

    /**
     * Parses a media type string, guessing from an extension when the string isn't a media type.
     *
     * @param aValue A media type string, which may be {@code null}
     * @return The media type, or {@code null} if none can be found
     */
    static MediaType parse(final String aValue) {
        final String value = aValue == null ? EMPTY : aValue;
        final Optional<MediaType> mediaType = MediaType.fromString(value);

        if (mediaType.isPresent()) {
            return mediaType.get();
        }

        // We take a stab at guessing based on the supplied value, as the Jackson deserializer does
        final String[] parts = value.split(Constants.SLASH);
        final Optional<MediaType> guess;

        if (parts.length > SINGLE_INSTANCE) {
            guess = MediaType.fromExt(parts[1], parts[0]);
        } else {
            guess = MediaType.fromExt(parts[0]);

            if (guess.isEmpty()) {
                LOGGER.warn(MessageCodes.JPA_133, aValue);
            }
        }

        return guess.orElse(null);
    }

    @Override
    public void toJson(final JsonWriter aWriter, final MediaType aValue) {
        if (aValue == null) {
            aWriter.nullValue();
        } else {
            aWriter.value(aValue.toString());
        }
    }
}
