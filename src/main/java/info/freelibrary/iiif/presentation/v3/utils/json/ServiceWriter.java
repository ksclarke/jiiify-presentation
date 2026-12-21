package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.ImageService;
import info.freelibrary.iiif.presentation.v3.services.ImageService2;
import info.freelibrary.iiif.presentation.v3.services.image.Format;
import info.freelibrary.iiif.presentation.v3.services.image.ImageAPI;
import info.freelibrary.iiif.presentation.v3.services.image.Quality;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import io.avaje.json.JsonWriter;

import java.util.List;
import java.util.Optional;

/**
 * Writes services, with their fields in a fixed order. Other services are written by {@link OtherServiceWriter}.
 */
final class ServiceWriter {

    /**
     * Prevents instantiation of this utility class.
     */
    private ServiceWriter() {
        // This is intentionally left empty
    }

    /**
     * Writes a service: an image service here, and any other through {@link OtherServiceWriter}.
     *
     * @param aWriter The JSON writer
     * @param aService The service
     */
    static void write(final JsonWriter aWriter, final Service aService) {
        if (aService instanceof ImageService) {
            writeImageService(aWriter, (ImageService) aService);
        } else {
            OtherServiceWriter.write(aWriter, aService);
        }
    }

    /**
     * Writes an image service, with its fields in a fixed order.
     *
     * @param aWriter The JSON writer
     * @param aService The image service
     */
    private static void writeImageService(final JsonWriter aWriter, final ImageService aService) {
        aWriter.beginObject();

        if (aService instanceof ImageService2) {
            writeOptional(aWriter, JsonKeys.V2_ID, aService.getID());
            writeOptional(aWriter, JsonKeys.V2_TYPE, aService.getType());
        } else {
            writeOptional(aWriter, JsonKeys.ID, aService.getID());
            writeOptional(aWriter, JsonKeys.TYPE, aService.getType());
        }

        writeOptional(aWriter, JsonKeys.PROFILE, aService.getProfile().map(Service.Profile::label));
        writeStrings(aWriter, ImageAPI.EXTRA_FORMATS, aService.getExtraFormats().stream().map(Format::label).toList());
        writeStrings(aWriter, ImageAPI.EXTRA_QUALITIES, aService.getExtraQualities().stream().map(Quality::label)
                .toList());
        writeOptional(aWriter, ImageAPI.PROTOCOL, aService.getProtocol());
        writeTiles(aWriter, aService.getTiles());

        if (aService.getHeight() != 0) {
            aWriter.name(JsonKeys.HEIGHT);
            aWriter.value(aService.getHeight());
        }

        if (aService.getWidth() != 0) {
            aWriter.name(JsonKeys.WIDTH);
            aWriter.value(aService.getWidth());
        }

        writeSizes(aWriter, aService.getSizes());
        writeServices(aWriter, aService.getServices());

        aWriter.endObject();
    }

    /**
     * Writes nested services, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aServices The nested services
     */
    static void writeServices(final JsonWriter aWriter, final List<Service> aServices) {
        if (!aServices.isEmpty()) {
            aWriter.name(JsonKeys.SERVICE);
            aWriter.beginArray();
            aServices.forEach(service -> write(aWriter, service));
            aWriter.endArray();
        }
    }

    /**
     * Writes an optional string field if it is present.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The optional value
     */
    private static void writeOptional(final JsonWriter aWriter, final String aName, final Optional<String> aValue) {
        if (aValue.isPresent()) {
            aWriter.name(aName);
            aWriter.value(aValue.get());
        }
    }

    /**
     * Writes a non-empty list of strings as a JSON array.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValues The string values
     */
    private static void writeStrings(final JsonWriter aWriter, final String aName, final List<String> aValues) {
        if (!aValues.isEmpty()) {
            aWriter.name(aName);
            aWriter.beginArray();
            aValues.forEach(aWriter::value);
            aWriter.endArray();
        }
    }

    /**
     * Writes the tiles of an image service, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aTiles The tiles
     */
    private static void writeTiles(final JsonWriter aWriter, final List<Tile> aTiles) {
        if (!aTiles.isEmpty()) {
            aWriter.name(ImageAPI.TILES);
            aWriter.beginArray();
            aTiles.forEach(tile -> writeTile(aWriter, tile));
            aWriter.endArray();
        }
    }

    /**
     * Writes a single tile, in height, width and scale factor order.
     *
     * @param aWriter The JSON writer
     * @param aTile The tile
     */
    static void writeTile(final JsonWriter aWriter, final Tile aTile) {
        aWriter.beginObject();
        writeDimensions(aWriter, aTile.getHeight(), aTile.getWidth());

        if (aTile.getScaleFactors().length > 0) {
            aWriter.name(ImageAPI.SCALE_FACTORS);
            aWriter.beginArray();

            for (final int factor : aTile.getScaleFactors()) {
                aWriter.value(factor);
            }

            aWriter.endArray();
        }

        aWriter.endObject();
    }

    /**
     * Writes the sizes of an image service, if there are any.
     *
     * @param aWriter The JSON writer
     * @param aSizes The sizes
     */
    private static void writeSizes(final JsonWriter aWriter, final List<Size> aSizes) {
        if (!aSizes.isEmpty()) {
            aWriter.name(ImageAPI.SIZES);
            aWriter.beginArray();

            aSizes.forEach(size -> writeSize(aWriter, size));
            aWriter.endArray();
        }
    }

    /**
     * Writes a single size, in height and width order.
     *
     * @param aWriter The JSON writer
     * @param aSize The size
     */
    static void writeSize(final JsonWriter aWriter, final Size aSize) {
        aWriter.beginObject();
        writeDimensions(aWriter, aSize.getHeight(), aSize.getWidth());
        aWriter.endObject();
    }

    /**
     * Writes a height and a width, leaving out any that are zero.
     *
     * @param aWriter The JSON writer
     * @param aHeight The height
     * @param aWidth The width
     */
    private static void writeDimensions(final JsonWriter aWriter, final int aHeight, final int aWidth) {
        if (aHeight != 0) {
            aWriter.name(JsonKeys.HEIGHT);
            aWriter.value(aHeight);
        }

        if (aWidth != 0) {
            aWriter.name(JsonKeys.WIDTH);
            aWriter.value(aWidth);
        }
    }
}
