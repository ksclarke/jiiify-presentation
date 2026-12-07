
package info.freelibrary.iiif.presentation.v3.properties;

import static info.freelibrary.util.Constants.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import info.freelibrary.iiif.presentation.v3.AbstractTest;
import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.content.ImageContent;
import info.freelibrary.iiif.presentation.v3.jsonb.IIIFJsonb;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;
import info.freelibrary.util.StringUtils;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Tests for the provider property.
 */
public class ProviderTest extends AbstractTest {

    /** Test fixture used by tests. */
    private static final File TEST_FIXTURE = new File("src/test/resources/json/provider.json");

    /** The active test's name. */
    @Rule
    public final TestName myTestName = new TestName();

    /** A test homepage. */
    private Homepage myHomepage;

    /** A test ID. */
    private String myID;

    /** A test label. */
    private Label myLabel;

    /** A test logo. */
    private ImageContent myLogo;

    /** A test seeAlso. */
    private SeeAlso mySeeAlso;

    /**
     * Sets up the tests.
     */
    @Before
    public final void setUp() {
        myID = UUID.randomUUID().toString();
        myLabel = new Label(myLoremIpsum.getTitle(5));
        myHomepage = new Homepage(myLoremIpsum.getUrl(), new Label(myLoremIpsum.getTitle(5)));
        myLogo = new ImageContent("https://library.ucla.edu/images/asdf/image.jpg");
        mySeeAlso = new SeeAlso(myLoremIpsum.getUrl(), ResourceTypes.TEXT);
    }

    /**
     * Tests {@code Provider} constructor.
     */
    @Test
    public final void testConstructorProviderFull() {
        final Provider provider1 = new Provider(myID, myLabel, myHomepage, myLogo).setSeeAlsoRefs(mySeeAlso);
        final Provider provider2 = new Provider(provider1);

        assertEquals(myID, provider2.getID());
        assertEquals(myLabel, provider2.getLabel());
        assertEquals(1, provider2.getHomepages().size());
        assertEquals(myHomepage, provider2.getHomepages().get(0));
        assertEquals(1, provider2.getSeeAlsoRefs().size());
        assertEquals(mySeeAlso, provider2.getSeeAlsoRefs().get(0));
    }

    /**
     * for {@link Provider#equals(Object)}.
     */
    @Test
    public final void testEqualsObject() {
        final Provider firstProvider = new Provider(myID, myLabel);
        final Provider secondProvider = new Provider(myID, myLabel);

        firstProvider.setHomepages(myHomepage).setLogos(myLogo).setSeeAlsoRefs(mySeeAlso);
        secondProvider.setHomepages(myHomepage).setLogos(myLogo).setSeeAlsoRefs(mySeeAlso);

        assertEquals(firstProvider, secondProvider);
    }

    /**
     * Tests method for {@link Provider#toString()}.
     */
    @Test
    public final void testFromToString() throws IOException {
        final String expected = StringUtils.read(TEST_FIXTURE);
        final Provider provider = IIIFJsonb.standard().type(Provider.class).fromJson(expected);
        final String found = IIIFJsonb.standard().type(Provider.class).toJson(provider);

        TestUtils.assertEquals(myTestName, expected, found);
    }

    /**
     * Tests method for {@link Provider#hashCode()}.
     */
    @Test
    public final void testHashCode() {
        final Provider firstProvider = new Provider(myID, myLabel);
        final Provider secondProvider = new Provider(myID, myLabel);

        firstProvider.setHomepages(myHomepage).setLogos(myLogo).setSeeAlsoRefs(mySeeAlso);
        secondProvider.setHomepages(myHomepage).setLogos(myLogo).setSeeAlsoRefs(mySeeAlso);

        assertEquals(firstProvider.hashCode(), secondProvider.hashCode());
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    public final void testProviderEqualsHashCode() {
        final Provider provider = new Provider(myID, myLabel);
        assertEquals(provider.hashCode(), provider.hashCode());
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    public final void testProviderEqualsHashCodeNot() {
        final Provider provider1 = new Provider(myID, myLabel);
        final Provider provider2 = new Provider(provider1);

        provider2.setID(myID + SLASH);
        assertNotEquals(provider1.hashCode(), provider2.hashCode());
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    public final void testProviderEqualsNull() {
        assertNotEquals(new Provider(myID, myLabel), null);
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    public final void testProviderEqualsSame() {
        final Provider provider = new Provider(myID, myLabel);
        assertEquals(provider, new Provider(provider));
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    public final void testProviderEqualsSameNot() {
        final Provider provider1 = new Provider(myID, myLabel);
        final Provider provider2 = new Provider(provider1).setID(myID + SLASH);

        assertNotEquals(provider1, provider2);
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    public final void testProviderEqualsSameObject() {
        final Provider provider = new Provider(myID, myLabel);
        assertEquals(provider, provider);
    }

    /**
     * Tests {@link Provider#equals(Object)}.
     */
    @Test
    @SuppressWarnings("unlikely-arg-type")
    public final void testProviderEqualsString() {
        final Provider provider = new Provider(myID, myLabel);
        assertNotEquals(provider, EMPTY);
    }

    /**
     * Tests method for {@link Provider#setHomepages(Homepage[])}.
     */
    @Test
    public final void testSetGetHomepagesHomepageArray() {
        final Provider provider = new Provider(myID, myLabel);

        assertEquals(0, provider.getHomepages().size());
        assertEquals(1, provider.setHomepages(myHomepage).getHomepages().size());
    }

    /**
     * Tests method for {@link Provider#setHomepages(List)}.
     */
    @Test
    public final void testSetGetHomepagesListOfHomepage() {
        final List<Homepage> list = Collections.singletonList(myHomepage);
        final Provider provider = new Provider(myID, myLabel);

        assertEquals(0, provider.getHomepages().size());
        assertEquals(1, provider.setHomepages(list).getHomepages().size());
    }

    /**
     * Tests method for {@link Provider#setID(String)}.
     */
    @Test
    public final void testSetGetID() {
        final String id = myLoremIpsum.getUrl();
        assertEquals(myID, new Provider(id, myLabel).setID(myID).getID());
    }

    /**
     * Tests method for {@link Provider#setLabel(Label)}.
     */
    @Test
    public final void testSetGetLabelLabel() {
        final Label label = new Label(myLoremIpsum.getTitle(5));
        assertEquals(myLabel, new Provider(myID, label).setLabel(myLabel).getLabel());
    }

    /**
     * Tests method for {@link Provider#setLogos(List)}.
     */
    @Test
    public final void testSetLogosListOfLogo() {
        final List<ImageContent> list = Arrays.asList(myLogo);
        final Provider provider = new Provider(myID, myLabel);

        assertEquals(0, provider.getLogos().size());
        assertEquals(1, provider.setLogos(list).getLogos().size());
    }

    /**
     * Tests method for {@link Provider#setLogos(ImageContent...)}.
     */
    @Test
    public final void testSetLogosLogoArray() {
        final Provider provider = new Provider(myID, myLabel);

        assertEquals(0, provider.getLogos().size());
        assertEquals(1, provider.setLogos(myLogo).getLogos().size());
    }

    /**
     * Tests method for {@link Provider#setSeeAlsoRefs(List)}.
     */
    @Test
    public final void testSetSeeAlsoRefsListOfSeeAlso() {
        final List<SeeAlso> list = Arrays.asList(mySeeAlso);
        final Provider provider = new Provider(myID, myLabel);

        assertEquals(0, provider.getSeeAlsoRefs().size());
        assertEquals(1, provider.setSeeAlsoRefs(list).getSeeAlsoRefs().size());
    }

    /**
     * Tests method for {@link Provider#setSeeAlsoRefs(SeeAlso[])}.
     */
    @Test
    public final void testSetSeeAlsoRefsSeeAlsoArray() {
        final Provider provider = new Provider(myID, myLabel);

        assertEquals(0, provider.getSeeAlsoRefs().size());
        assertEquals(1, provider.setSeeAlsoRefs(mySeeAlso).getSeeAlsoRefs().size());
    }
}
