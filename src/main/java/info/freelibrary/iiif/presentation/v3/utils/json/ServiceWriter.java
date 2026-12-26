package info.freelibrary.iiif.presentation.v3.utils.json;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.AuthCookieService;
import info.freelibrary.iiif.presentation.v3.services.AuthTokenService1;
import info.freelibrary.iiif.presentation.v3.services.GeoJsonService;
import info.freelibrary.iiif.presentation.v3.services.ImageService;
import info.freelibrary.iiif.presentation.v3.services.ImageService2;
import info.freelibrary.iiif.presentation.v3.services.ImageService3;
import info.freelibrary.iiif.presentation.v3.services.OtherService2;
import info.freelibrary.iiif.presentation.v3.services.OtherService3;
import info.freelibrary.iiif.presentation.v3.services.PhysicalDimsService;
import info.freelibrary.iiif.presentation.v3.services.image.ImageAPI;
import info.freelibrary.iiif.presentation.v3.services.image.Size;
import info.freelibrary.iiif.presentation.v3.services.image.Tile;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.util.Labeled;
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
     * Writes a service: an image service here, and any other through {@link OtherServiceWriter}. {@link Service} is
     * sealed, so this switch has to handle every kind of service; a new one doesn't compile until it's added here.
     *
     * @param aWriter The JSON writer
     * @param aService The service
     */
    static void write(final JsonWriter aWriter, final Service aService) {
        switch (aService) {
            case final ImageService image -> writeImageService(aWriter, image);
            case final AuthCookieService cookie -> OtherServiceWriter.writeCookie(aWriter, cookie);
            case final AuthTokenService1 token -> OtherServiceWriter.writeToken(aWriter, token);
            case final PhysicalDimsService dims -> OtherServiceWriter.writePhysicalDims(aWriter, dims);
            case final GeoJsonService geoJson -> OtherServiceWriter.writeGeoJson(aWriter, geoJson);
            case final OtherService2 v2 -> OtherServiceWriter.writeOther(aWriter, v2, true);
            case final OtherService3 v3 -> OtherServiceWriter.writeOther(aWriter, v3, false);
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

        final List<String> formats = labels(aService.getExtraFormats());
        final List<String> qualities = labels(aService.getExtraQualities());
        final List<String> features = labels(aService.getExtraFeatures());
        final Optional<String> profile = aService.getProfile().map(Service.Profile::label);
        final boolean version2 = aService instanceof ImageService2;

        if (version2 && hasVersion2ProfileObject(aService, formats, qualities, features)) {
            writeVersion2Profile(aWriter, profile, aService, formats, qualities, features);
        } else {
            writeOptional(aWriter, JsonKeys.PROFILE, profile);

            if (aService instanceof final ImageService3 v3) {
                writeStrings(aWriter, ImageAPI.PREFERRED_FORMATS, labels(v3.getPreferredFormats()));
            }

            writeStrings(aWriter, ImageAPI.EXTRA_FORMATS, formats);
            writeStrings(aWriter, ImageAPI.EXTRA_QUALITIES, qualities);
            writeStrings(aWriter, ImageAPI.EXTRA_FEATURES, features);
        }
        writeOptional(aWriter, ImageAPI.PROTOCOL, aService.getProtocol());
        writeTiles(aWriter, aService.getTiles());

        aService.getHeight().ifPresent(height -> writeInt(aWriter, JsonKeys.HEIGHT, height));
        aService.getWidth().ifPresent(width -> writeInt(aWriter, JsonKeys.WIDTH, width));

        if (!version2) {
            writeMaxSizes(aWriter, aService);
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
     * Writes an integer field.
     *
     * @param aWriter The JSON writer
     * @param aName The field name
     * @param aValue The value
     */
    private static void writeInt(final JsonWriter aWriter, final String aName, final int aValue) {
        aWriter.name(aName);
        aWriter.value(aValue);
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
     * Gets the labels of some labelled values.
     *
     * @param aValues Labelled values
     * @return Their labels
     */
    private static List<String> labels(final List<? extends Labeled> aValues) {
        return aValues.stream().map(Labeled::label).toList();
    }

    /**
     * Tells whether an Image API 2 service needs an object in its profile array.
     *
     * @param aService An Image API 2 service
     * @param aFormats The extra formats' labels
     * @param aQualities The extra qualities' labels
     * @param aFeatures The extra features' labels
     * @return Whether the service has anything that goes in the object
     */
    private static boolean hasVersion2ProfileObject(final ImageService aService, final List<String> aFormats,
            final List<String> aQualities, final List<String> aFeatures) {
        final boolean hasLists = !(aFormats.isEmpty() && aQualities.isEmpty() && aFeatures.isEmpty());
        final boolean hasMaxSizes = aService.getMaxWidth().isPresent() || aService.getMaxHeight().isPresent()
                || aService.getMaxArea().isPresent();

        return hasLists || hasMaxSizes;
    }

    /**
     * Writes the profile of an Image API 2 service. Version 2 has no top-level fields for the extra formats,
     * qualities and features, or for the largest sizes, so they go in an object after the profile's label, in the
     * profile array.
     *
     * @param aWriter The JSON writer
     * @param aProfile The profile's label, if there is one
     * @param aService The image service
     * @param aFormats The extra formats' labels
     * @param aQualities The extra qualities' labels
     * @param aFeatures The extra features' labels
     */
    private static void writeVersion2Profile(final JsonWriter aWriter, final Optional<String> aProfile,
            final ImageService aService, final List<String> aFormats, final List<String> aQualities,
            final List<String> aFeatures) {
        aWriter.name(JsonKeys.PROFILE);
        aWriter.beginArray();
        aProfile.ifPresent(aWriter::value);
        aWriter.beginObject();
        writeStrings(aWriter, ImageAPI.FORMATS, aFormats);
        writeStrings(aWriter, ImageAPI.QUALITIES, aQualities);
        writeStrings(aWriter, ImageAPI.SUPPORTS, aFeatures);
        writeMaxSizes(aWriter, aService);
        aWriter.endObject();
        aWriter.endArray();
    }

    /**
     * Writes the largest width, height and area of an image service, if it has them.
     *
     * @param aWriter The JSON writer
     * @param aService The image service
     */
    private static void writeMaxSizes(final JsonWriter aWriter, final ImageService aService) {
        aService.getMaxWidth().ifPresent(width -> writeInt(aWriter, ImageAPI.MAX_WIDTH, width));
        aService.getMaxHeight().ifPresent(height -> writeInt(aWriter, ImageAPI.MAX_HEIGHT, height));
        aService.getMaxArea().ifPresent(area -> {
            aWriter.name(ImageAPI.MAX_AREA);
            aWriter.value(area);
        });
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
