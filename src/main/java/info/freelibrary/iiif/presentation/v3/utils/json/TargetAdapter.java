package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.annotation.SpecificResource;
import info.freelibrary.iiif.presentation.v3.annotation.Target;
import info.freelibrary.iiif.presentation.v3.properties.PartOf;
import info.freelibrary.iiif.presentation.v3.properties.selectors.Selector;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonReader.Token;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A JSONB adapter for annotation targets.
 */
public final class TargetAdapter implements JsonAdapter<Target> {

    /** The adapter used for {@code partOf} values. */
    private final JsonAdapter<PartOf> myPartOfAdapter;

    /** The adapter for selectors. */
    private final JsonAdapter<Selector> mySelectorAdapter;

    /** The avaje JSON configuration. */
    private final Jsonb myJsonb;

    /**
     * Creates a target adapter.
     *
     * @param aJsonb The avaje JSON configuration
     */
    public TargetAdapter(final Jsonb aJsonb) {
        myPartOfAdapter = aJsonb.adapter(PartOf.class);
        mySelectorAdapter = aJsonb.adapter(Selector.class);
        myJsonb = aJsonb;
    }

    @Override
    public Target fromJson(final JsonReader aReader) {
        if (aReader.currentToken() == Token.STRING) {
            return new Target(aReader.readString());
        }

        if (aReader.currentToken() != Token.BEGIN_OBJECT) {
            throw new IllegalArgumentException("Expected a target object or URI string");
        }

        final TargetFields fields = new TargetFields();

        aReader.beginObject();

        while (aReader.hasNextField()) {
            fields.read(aReader.nextField(), aReader);
        }

        aReader.endObject();

        return fields.toTarget();
    }

    @Override
    public void toJson(final JsonWriter aWriter, final Target aTarget) {
        final Optional<String> type = aTarget.getType();

        if (type.isEmpty()) {
            aWriter.value(aTarget.getID());
            return;
        }

        switch (type.get()) {
            case ResourceTypes.SPECIFIC_RESOURCE -> writeSpecificResource(aWriter, (SpecificResource) aTarget);
            case ResourceTypes.MANIFEST, ResourceTypes.CANVAS -> writeCanvas(aWriter, aTarget);
            default -> aWriter.value(aTarget.getID());
        }
    }

    /**
     * Reads a JSON value that may be null.
     *
     * @param aReader The JSON reader
     * @return The value, or {@code null}
     */
    private static String readNullableString(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            return skipNull(aReader);
        }

        return aReader.readString();
    }

    /**
     * Reads a JSON value that may be null into a tree.
     *
     * @param aReader The JSON reader
     * @return The value as a tree, or {@code null}
     */
    private static JsonTree readNullableTree(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        return JsonTrees.read(aReader);
    }

    /**
     * Reads a selector that may be null.
     *
     * @param aReader The JSON reader
     * @return The selector, or {@code null}
     */
    private Selector readNullableSelector(final JsonReader aReader) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
            return null;
        }

        return mySelectorAdapter.fromJson(aReader);
    }

    /**
     * Consumes a null JSON value.
     *
     * @param aReader The JSON reader
     * @return {@code null}
     */
    private static String skipNull(final JsonReader aReader) {
        aReader.skipValue();
        return null;
    }

    /**
     * Reads one or more partOf values.
     *
     * @param aReader The JSON reader
     * @param aPartOfs The output list
     */
    private void readPartOfs(final JsonReader aReader, final List<PartOf> aPartOfs) {
        if (aReader.isNullValue()) {
            aReader.skipValue();
        } else if (aReader.currentToken() == Token.BEGIN_ARRAY) {
            aReader.beginArray();

            while (aReader.hasNextElement()) {
                aPartOfs.add(myPartOfAdapter.fromJson(aReader));
            }

            aReader.endArray();
        } else {
            aPartOfs.add(myPartOfAdapter.fromJson(aReader));
        }
    }

    /**
     * Writes a SpecificResource target.
     *
     * @param aWriter The JSON writer
     * @param aResource The target resource
     */
    private void writeSpecificResource(final JsonWriter aWriter, final SpecificResource aResource) {
        aWriter.beginObject();

        if (aResource.getID() != null) {
            aWriter.name(JsonKeys.ID);
            aWriter.value(aResource.getID());
        }

        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.SPECIFIC_RESOURCE);
        aWriter.name(JsonKeys.SOURCE);
        ContentResources.write(myJsonb, aWriter, aResource.getSource());
        aResource.getSelector().ifPresent(selector -> {
            aWriter.name(JsonKeys.SELECTOR);
            mySelectorAdapter.toJson(aWriter, selector);
        });
        aResource.getStyleClass().ifPresent(styleClass -> {
            aWriter.name(JsonKeys.STYLE_CLASS);
            aWriter.value(styleClass);
        });

        aWriter.endObject();
    }

    /**
     * Writes a Canvas or Manifest target using the project's established Canvas type output.
     *
     * @param aWriter The JSON writer
     * @param aTarget The target
     */
    private void writeCanvas(final JsonWriter aWriter, final Target aTarget) {
        aWriter.beginObject();

        if (aTarget.getID() != null) {
            aWriter.name(JsonKeys.ID);
            aWriter.value(aTarget.getID());
        }

        aWriter.name(JsonKeys.TYPE);
        aWriter.value(ResourceTypes.CANVAS);

        if (!aTarget.getPartOfs().isEmpty()) {
            aWriter.name(JsonKeys.PART_OF);
            aWriter.beginArray();

            for (final PartOf partOf : aTarget.getPartOfs()) {
                myPartOfAdapter.toJson(aWriter, partOf);
            }

            aWriter.endArray();
        }

        aWriter.endObject();
    }

    /**
     * Collects target fields while streaming and builds the matching target.
     */
    private final class TargetFields {

        /** The partOf values. */
        private final List<PartOf> myPartOfs = new ArrayList<>();

        /** The target ID. */
        private String myID;

        /** The target type. */
        private String myType;

        /** The SpecificResource source. */
        private JsonTree mySource;

        /** The SpecificResource selector. */
        private Selector mySelector;

        /** The SpecificResource style class. */
        private String myStyleClass;

        /**
         * Reads the value of one target field.
         *
         * @param aField The field name
         * @param aReader The JSON reader, positioned at the field's value
         */
        void read(final String aField, final JsonReader aReader) {
            switch (aField) {
                case JsonKeys.ID -> myID = readNullableString(aReader);
                case JsonKeys.TYPE -> myType = readNullableString(aReader);
                case JsonKeys.SOURCE -> mySource = readNullableTree(aReader);
                case JsonKeys.SELECTOR -> mySelector = readNullableSelector(aReader);
                case JsonKeys.STYLE_CLASS -> myStyleClass = readNullableString(aReader);
                case JsonKeys.PART_OF -> readPartOfs(aReader, myPartOfs);
                default -> aReader.skipValue();
            }
        }

        /**
         * Builds a target from the collected fields.
         *
         * @return A target
         * @throws IllegalArgumentException If the target type isn't supported
         */
        Target toTarget() {
            if (ResourceTypes.SPECIFIC_RESOURCE.equals(myType)) {
                return toSpecificResource();
            }

            if (ResourceTypes.CANVAS.equals(myType)) {
                return myPartOfs.isEmpty() ? new Target(myID) : new Target(myID, myType, myPartOfs);
            }

            throw new IllegalArgumentException("Unsupported target type: " + myType);
        }

        /**
         * Builds a SpecificResource target from the collected fields.
         *
         * @return A SpecificResource target
         * @throws IllegalArgumentException If the source is missing
         */
        private SpecificResource toSpecificResource() {
            if (mySource == null) {
                throw new IllegalArgumentException("A SpecificResource target requires a source");
            }

            final SpecificResource specificResource = new SpecificResource(TargetSources.read(myJsonb, mySource));

            if (mySelector != null) {
                specificResource.setSelector(mySelector);
            }

            if (myStyleClass != null) {
                specificResource.setStyleClass(myStyleClass);
            }

            if (myID != null) {
                specificResource.setID(myID);
            }

            return specificResource;
        }
    }
}
