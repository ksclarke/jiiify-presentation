
package info.freelibrary.iiif.presentation.v3.properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.thedeanda.lorem.LoremIpsum;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.iiif.presentation.v3.utils.TestUtils;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.StringUtils;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Spliterator;

/**
 * Tests internationalizations.
 */
public class I18nTest {

    /** Sample I18n value. */
    private static final String AR_LATN = "ar-Latn";

    /** Logger for the tests. */
    private static final Logger LOGGER = LoggerFactory.getLogger(I18nTest.class, MessageCodes.BUNDLE);

    /** Undefined value constant. */
    private static final String UNDEFINED = "und";

    /** The active test's name. **/
    @Rule
    public final TestName myTestName = new TestName();

    /** Sample test data. */
    private LoremIpsum myLorem;

    /** Sample HTML data. */
    private String myTestHTML;

    /** Sample test string. */
    private String myTestString;

    /**
     * Sets up the tests.
     */
    @Before
    public void setUp() {
        myLorem = LoremIpsum.getInstance();
        myTestHTML = myLorem.getHtmlParagraphs(1, 1);
        myTestString = myLorem.getWords(3, 6);
    }

    /**
     * Tests addString() really does add a new string to the list.
     */
    @Test
    public final void testAddString() {
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, myTestString);

        if (!i18n.addValue(myTestString)) {
            fail(LOGGER.getMessage(MessageCodes.JPA_021, myTestString));
        }

        assertEquals(2, i18n.size());
    }

    /**
     * Tests addStrings() really does add a new string to the list.
     */
    @Test
    public final void testAddStrings() {
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, myTestString);
        final List<String> strings = Arrays.asList(myTestString, myTestString);

        if (!i18n.addValues(strings)) {
            fail(LOGGER.getMessage(MessageCodes.JPA_021, StringUtils.toString(strings.toArray(), ' ')));
        }

        assertEquals(3, i18n.size());
    }

    /**
     * Tests that HTML is allowed when appropriate.
     */
    @Test
    public final void testAllowedHTML() {
        try {
            new I18n(I18n.DEFAULT_LANG, myTestHTML, true);
        } catch (final IllegalArgumentException details) {
            fail(details.getMessage());
        }
    }

    /**
     * Tests the clearStrings() method.
     */
    @Test
    public final void testClearStrings() {
        final List<String> strings = Arrays.asList(myTestString, myTestString);

        assertEquals(0, new I18n(I18n.DEFAULT_LANG, strings).clear().size());
    }

    /**
     * Tests the value forEach() method.
     */
    @Test
    public final void testForEach() {
        final List<String> strings = Arrays.asList(myTestString, myTestString, myTestString);
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, strings);

        i18n.forEach(string -> {
            assertEquals(myTestString, string);
        });
    }

    /**
     * Tests getStrings() from an array string source.
     */
    @Test
    public final void testGetStringsListSource() {
        final List<String> strings = Arrays.asList(myTestString);
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, strings);

        assertEquals(strings, i18n.getValues());
    }

    /**
     * Tests getStrings() from a single string source.
     */
    @Test
    public final void testGetStringsSingleStringSource() {
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, myTestString);
        final List<String> strings = Arrays.asList(myTestString);

        assertEquals(strings, i18n.getValues());
    }

    /**
     * Test that checks that angle brackets alone don't get recognized as HTML.
     */
    @Test
    public final void testHtmlLikeString() {
        try {
            new I18n(I18n.DEFAULT_LANG, "If A<B then B>A", false);
        } catch (final IllegalArgumentException details) {
            fail(details.getMessage());
        }
    }

    /**
     * Tests a hyphenated language tag value.
     */
    @Test
    public final void testHyphenatedLangTag() {
        final I18n i18n = new I18n(AR_LATN.toLowerCase(), myTestString);
        final List<String> strings = Arrays.asList(myTestString);

        assertEquals(AR_LATN, i18n.getLang());
        assertEquals(strings, i18n.getValues());
    }

    /**
     * Tests the string iterator.
     */
    @Test
    public final void testIterator() {
        final List<String> strings = Arrays.asList(myTestString, myTestString, myTestString);
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, strings);
        final Iterator<String> iterator = i18n.iterator();

        int count = 0;

        while (iterator.hasNext()) {
            assertEquals(myTestString, iterator.next());
            count += 1;
        }

        assertEquals(3, count);
    }

    /**
     * Tests the use of the "none" language tag.
     */
    @Test
    public final void testNoneLangTag() {
        assertEquals(I18n.DEFAULT_LANG, new I18n(I18n.DEFAULT_LANG, myTestString).getLang());
    }

    /**
     * Tests that an exception is thrown if an unknown language tag is supplied.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testNonsenseLangTag() {
        new I18n("THIS_SHOULD_THROW_EXCEPTION", myTestString);
    }

    /**
     * Tests getting and setting language tags.
     */
    @Test
    public final void testSetLanguageTag() {
        assertEquals(I18n.DEFAULT_LANG, new I18n(AR_LATN, myTestString).setLang(I18n.DEFAULT_LANG).getLang());
    }

    /**
     * Tests setting undefined language tag.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testSetUndefinedLanguageTag() {
        new I18n(UNDEFINED, myTestString);
    }

    /**
     * Tests setting an undefined language tag via the setLanguageTag() method.
     */
    @Test(expected = IllegalArgumentException.class)
    public final void testSetUndefinedLanguageTagInMethod() {
        new I18n(I18n.DEFAULT_LANG, myTestString).setLang(UNDEFINED);
    }

    /**
     * Tests the value spliterator.
     */
    @Test
    public final void testSpliterator() {
        final List<String> strings = Arrays.asList(myTestString, myTestString, myTestString);
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, strings);
        final Spliterator<String> spliterator = i18n.spliterator();

        spliterator.forEachRemaining(string -> {
            assertEquals(myTestString, string);
        });
    }

    /**
     * Tests toJSON() method. test0004WithMinter
     */
    @Test
    public final void testToString() {
        final List<String> strings = Arrays.asList("one two", "three four", "five six");
        final I18n i18n = new I18n(I18n.DEFAULT_LANG, strings);
        final String expected = """
            {
              "none" : [
                "one two",
                "three four",
                "five six"
              ]
            }""";

        TestUtils.assertEquals(myTestName, expected, i18n.toString());
    }
}
