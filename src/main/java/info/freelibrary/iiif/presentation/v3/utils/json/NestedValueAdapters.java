package info.freelibrary.iiif.presentation.v3.utils.json;

import java.time.ZonedDateTime;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

import info.freelibrary.iiif.presentation.v3.Range;
import info.freelibrary.iiif.presentation.v3.SupplementaryAnnotations;
import info.freelibrary.iiif.presentation.v3.annotation.Motivation;
import info.freelibrary.iiif.presentation.v3.exts.geo.Geometry;
import info.freelibrary.iiif.presentation.v3.exts.geo.NavPlaceFeature;
import info.freelibrary.iiif.presentation.v3.exts.geo.Properties;
import info.freelibrary.iiif.presentation.v3.properties.NavDate;
import info.freelibrary.iiif.presentation.v3.properties.Property;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.jsonb.Jsonb;

/**
 * Adapters for values that are usually written inside a parent resource, so they can also be read and written on
 * their own. Each one reuses the code its parent's adapter uses, so the standalone form matches the nested one.
 */
final class NestedValueAdapters {

    /**
     * Prevents instantiation of this registration class.
     */
    private NestedValueAdapters() {
        // This intentionally left empty
    }

    /**
     * Registers the standalone adapters for nested values.
     *
     * @param aBuilder The builder to add the adapters to
     * @return The builder
     */
    static Jsonb.Builder register(final Jsonb.Builder aBuilder) {
        return aBuilder
                .add(NavDate.class, tree(node -> new NavDate(ZonedDateTime.parse(node.asText())),
                        (writer, navDate) -> writer.value(navDate.getString())))
                .add(Motivation.class, tree(node -> new Motivation(node.asText()),
                        (writer, motivation) -> writer.value(motivation.label())))
                .add(SupplementaryAnnotations.class,
                        tree(RangeAdapter::readSupplementary, RangeAdapter::writeSupplementary))
                .add(Size.class, tree(ImageServiceReader::readSize, ServiceWriter::writeSize))
                .add(Tile.class, tree(ImageServiceReader::readTile, ServiceWriter::writeTile))
                .add(Geometry.class, tree(GeoJsonCodec::readGeometry, GeoJsonCodec::writeGeometry))
                .add(Properties.class, tree(GeoJsonCodec::readProperties, GeoJsonCodec::writeProperties))
                .add(Property.class, tree(NestedValueAdapters::readProperty, NestedValueAdapters::writeProperty))
                .add(NavPlaceFeature.class, tree(NavPlaceAdapter::readFeature, NavPlaceAdapter::writeFeature))
                .add(Range.Item.class, RangeItemAdapter::new);
    }

    /**
     * Creates an adapter that reads a value from its JSON tree and writes it with the supplied writer.
     *
     * @param <T> The type of value
     * @param aReader Builds a value from its tree
     * @param aWriter Writes a value
     * @return A builder for the adapter
     */
    private static <T> Jsonb.AdapterBuilder tree(final Function<JsonTree, T> aReader,
            final BiConsumer<JsonWriter, T> aWriter) {
        return jsonb -> new TreeAdapter<>(aReader, aWriter);
    }

    /**
     * Reads a single navPlace feature property, written on its own as an object with one field: the property's name,
     * mapped to its language map.
     *
     * @param aNode The property tree
     * @return The property
     * @throws IllegalArgumentException If the tree isn't an object with exactly one field
     */
    private static Property readProperty(final JsonTree aNode) {
        if (!aNode.isObject() || aNode.size() != 1) {
            throw new IllegalArgumentException("A property must be an object with a single field: " + aNode);
        }

        final Iterator<Map.Entry<String, JsonTree>> fields = aNode.fields();
        final Map.Entry<String, JsonTree> field = fields.next();

        return new Property(field.getKey(), I18nCodec.fromTree(field.getValue()));
    }

    /**
     * Writes a single navPlace feature property as an object with one field, as it appears among a feature's
     * properties.
     *
     * @param aWriter The JSON writer
     * @param aProperty The property
     */
    private static void writeProperty(final JsonWriter aWriter, final Property aProperty) {
        aWriter.beginObject();
        aWriter.name(aProperty.getName());
        I18nCodec.writeObject(aWriter, aProperty.getI18ns());
        aWriter.endObject();
    }

    /**
     * An adapter that reads a value from its JSON tree.
     *
     * @param <T> The type of value
     */
    private static final class TreeAdapter<T> implements JsonAdapter<T> {

        /** Builds a value from its tree. */
        private final Function<JsonTree, T> myReader;

        /** Writes a value. */
        private final BiConsumer<JsonWriter, T> myWriter;

        /**
         * Creates a tree adapter.
         *
         * @param aReader Builds a value from its tree
         * @param aWriter Writes a value
         */
        private TreeAdapter(final Function<JsonTree, T> aReader, final BiConsumer<JsonWriter, T> aWriter) {
            myReader = aReader;
            myWriter = aWriter;
        }

        @Override
        public T fromJson(final JsonReader aReader) {
            return myReader.apply(JsonTrees.read(aReader));
        }

        @Override
        public void toJson(final JsonWriter aWriter, final T aValue) {
            myWriter.accept(aWriter, aValue);
        }
    }

    /**
     * An adapter for a single range item, which reuses the range adapter's item code.
     */
    private static final class RangeItemAdapter implements JsonAdapter<Range.Item> {

        /** The range adapter whose item code is reused. */
        private final RangeAdapter myRangeAdapter;

        /**
         * Creates a range item adapter.
         *
         * @param aJsonb The JSON builder that holds the adapters for the values in a range item
         */
        private RangeItemAdapter(final Jsonb aJsonb) {
            myRangeAdapter = new RangeAdapter(aJsonb);
        }

        @Override
        public Range.Item fromJson(final JsonReader aReader) {
            return myRangeAdapter.toItem(JsonTrees.read(aReader));
        }

        @Override
        public void toJson(final JsonWriter aWriter, final Range.Item aItem) {
            myRangeAdapter.writeItem(aWriter, aItem.getResource());
        }
    }
}
