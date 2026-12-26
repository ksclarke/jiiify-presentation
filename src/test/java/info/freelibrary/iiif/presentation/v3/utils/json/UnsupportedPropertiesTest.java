package info.freelibrary.iiif.presentation.v3.utils.json;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import info.freelibrary.iiif.presentation.v3.Service;
import info.freelibrary.iiif.presentation.v3.services.ImageService3;
import info.freelibrary.iiif.presentation.v3.services.image.Feature;

import io.avaje.jsonb.Jsonb;

/**
 * Tests that properties services don't support are warned about once, and dropped. Warnings are only logged the first
 * time a class and property are seen, so each test uses property names of its own.
 */
public class UnsupportedPropertiesTest {

    /** An Image API 3 service, with a placeholder for the properties to add. */
    private static final String IMAGE_SERVICE = """
        {"id":"https://example.org/image-service","type":"ImageService3","profile":"level2"%s}""";

    /** The logger the warnings are written to. */
    private final Logger myLogger = (Logger) LoggerFactory.getLogger(UnsupportedProperties.class);

    /** Collects the logged warnings. */
    private final ListAppender<ILoggingEvent> myAppender = new ListAppender<>();

    /**
     * Starts collecting the logged warnings.
     */
    @Before
    public final void setUp() {
        myAppender.start();
        myLogger.addAppender(myAppender);
    }

    /**
     * Stops collecting the logged warnings.
     */
    @After
    public final void tearDown() {
        myLogger.detachAppender(myAppender);
        myAppender.stop();
    }

    /**
     * Tests that an unsupported property is warned about the first time only, and isn't written back.
     */
    @Test
    public final void testPropertyWarnedOnce() {
        final String json = roundTrip(String.format(IMAGE_SERVICE, ",\"rightsOnce\":\"https://example.org/rights\""));

        roundTrip(String.format(IMAGE_SERVICE, ",\"rightsOnce\":\"https://example.org/other-rights\""));

        assertFalse(json, json.contains("rightsOnce"));
        assertEquals(List.of("Ignoring unsupported property 'rightsOnce' on ImageService3; later occurrences won't be "
                + "logged"), messages());
    }

    /**
     * Tests that a second unsupported property on the same class is still warned about.
     */
    @Test
    public final void testEachPropertyWarned() {
        roundTrip(String.format(IMAGE_SERVICE, ",\"partOfFirst\":[],\"partOfSecond\":[]"));

        assertEquals(2, messages().size());
    }

    /**
     * Tests that an unknown feature is warned about and left out, while known ones are kept.
     */
    @Test
    public final void testUnknownFeature() {
        final String features = ",\"extraFeatures\":[\"mirroring\",\"https://example.org/feature/teleport\"]";
        final ImageService3 service = (ImageService3) read(String.format(IMAGE_SERVICE, features));

        assertEquals(List.of(Feature.MIRRORING), service.getExtraFeatures());
        assertTrue(messages().get(0), messages().get(0).startsWith(
                "Ignoring unsupported value 'https://example.org/feature/teleport' of 'extraFeatures'"));
    }

    /**
     * Reads a service.
     *
     * @param aJson A service's JSON
     * @return The service
     */
    private static Service read(final String aJson) {
        return IIIFJsonb.standard().type(Service.class).fromJson(aJson);
    }

    /**
     * Reads a service and writes it back.
     *
     * @param aJson A service's JSON
     * @return The JSON that was written
     */
    private static String roundTrip(final String aJson) {
        final Jsonb jsonb = IIIFJsonb.standard();

        return jsonb.type(Service.class).toJson(read(aJson));
    }

    /**
     * Gets the messages that have been logged.
     *
     * @return The logged messages
     */
    private List<String> messages() {
        return myAppender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }
}
