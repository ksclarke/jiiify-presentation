package info.freelibrary.iiif.presentation.v3.utils.json;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;

import info.freelibrary.iiif.presentation.v3.properties.Start;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

/**
 * An avaje adapter for a start, using only the public model API. A start is either a canvas or a specific resource
 * with a canvas source and a selector.
 */
public final class StartAdapter implements JsonAdapter<Start> {

    /** The selector adapter, which reads and writes the start's selector. */
    private final JsonAdapter<Selector> mySelectorAdapter;

    /**
     * Creates a start adapter.
     *
     * @param aSelectorAdapter The adapter for the start's selector
     */
    public StartAdapter(final JsonAdapter<Selector> aSelectorAdapter) {
        mySelectorAdapter = aSelectorAdapter;
    }

    /**
     * Reads a start from the stream.
     *
     * @param aReader The JSON reader
     * @return The start
     * @throws IllegalArgumentException If the start has no ID
     */
    @Override
    public Start fromJson(final JsonReader aReader) {
        final StartFields fields = new StartFields();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            final String name = aReader.nextField();

            if (JsonKeys.ID.equals(name)) {
                fields.myID = aReader.readString();
            } else if (JsonKeys.SOURCE.equals(name)) {
                fields.mySource = aReader.readString();
            } else if (JsonKeys.SELECTOR.equals(name)) {
                fields.mySelector = mySelectorAdapter.fromJson(aReader);
            } else {
                aReader.skipValue();
            }
        }

        aReader.endObject();

        return fields.build();
    }

    /**
     * Writes a start to the stream.
     *
     * @param aWriter The JSON writer
     * @param aStart The start
     */
    @Override
    public void toJson(final JsonWriter aWriter, final Start aStart) {
        aWriter.beginObject();
        aWriter.name(JsonKeys.ID);
        aWriter.value(aStart.getID());
        aWriter.name(JsonKeys.TYPE);
        aWriter.value(aStart.getType());

        if (aStart.getSource().isPresent()) {
            aWriter.name(JsonKeys.SOURCE);
            aWriter.value(aStart.getSource().get());
        }

        if (aStart.getSelector().isPresent()) {
            aWriter.name(JsonKeys.SELECTOR);
            mySelectorAdapter.toJson(aWriter, aStart.getSelector().get());
        }

        aWriter.endObject();
    }

    /**
     * The fields of a start as they are read from the stream.
     */
    private static final class StartFields {

        /** The start ID. */
        private String myID;

        /** The start source, which is present for a specific resource start. */
        private String mySource;

        /** The start selector, which is present for a specific resource start. */
        private Selector mySelector;

        /**
         * Builds the start from the fields that were read.
         *
         * @return The start
         * @throws IllegalArgumentException If the start has no ID
         */
        private Start build() {
            if (myID == null) {
                throw new IllegalArgumentException("A start requires an ID");
            }

            return mySource == null ? new Start(myID) : new Start(myID, mySource, mySelector);
        }
    }
}
