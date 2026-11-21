package info.freelibrary.iiif.presentation.v3.jsonb;

import com.fasterxml.jackson.databind.JsonNode;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Compares JSON trees while allowing the known equivalent forms used by IIIF cookbook fixtures.
 */
final class JsonEquivalence {

    /** The FragmentSelector type label. */
    private static final String FRAGMENT_SELECTOR = "FragmentSelector";

    /** The type property name. */
    private static final String TYPE = "type";

    /** The navDate property name. */
    private static final String NAV_DATE = "navDate";

    /** The fields where the spec allows either a single value or an array. */
    private static final Set<String> SINGLE_OR_ARRAY =
            Set.of(JsonKeys.LANGUAGE, JsonKeys.CONTEXT, JsonKeys.MOTIVATION);

    /** The fields where an empty array is equivalent to being absent. */
    private static final Set<String> EMPTY_ARRAY_OR_ABSENT = Set.of(JsonKeys.ITEMS, JsonKeys.ANNOTATIONS);

    /**
     * Prevents instantiation of this utility class.
     */
    private JsonEquivalence() {
        // This intentionally left empty
    }

    /**
     * Checks whether two trees are equivalent, allowing single values and one-element arrays under {@code language},
     * {@code @context} and {@code motivation}, string references under {@code first} or {@code last}, and the default
     * media-fragment {@code conformsTo} value.
     *
     * @param aExpected The original fragment
     * @param aActual The round trip output
     * @return {@code true} if the trees are equivalent
     */
    static boolean equivalent(final JsonNode aExpected, final JsonNode aActual) {
        return equivalent(aExpected, aActual, null);
    }

    /**
     * Checks whether two trees are equivalent within the context of a JSON field.
     *
     * @param aExpected The expected node
     * @param aActual The actual node
     * @param aField The field containing these nodes
     * @return {@code true} if the nodes are equivalent
     */
    private static boolean equivalent(final JsonNode aExpected, final JsonNode aActual, final String aField) {
        if (aExpected.isArray() && aActual.isArray()) {
            if (aExpected.size() != aActual.size()) {
                return false;
            }

            for (int index = 0; index < aExpected.size(); index++) {
                if (!equivalent(aExpected.get(index), aActual.get(index), aField)) {
                    return false;
                }
            }

            return true;
        }

        final boolean lenient = aField != null && SINGLE_OR_ARRAY.contains(aField);

        if (lenient && aExpected.isArray() && aExpected.size() == 1) {
            return equivalent(aExpected.get(0), aActual, aField);
        }

        if (lenient && aActual.isArray() && aActual.size() == 1) {
            return equivalent(aExpected, aActual.get(0), aField);
        }

        if (aExpected.isTextual() && aActual.isTextual() && NAV_DATE.equals(aField)) {
            return equivalentDates(aExpected.asText(), aActual.asText());
        }

        if (aExpected.isTextual() && aActual.isObject() && isReferenceField(aField)) {
            return isStringReference(aExpected, aActual);
        }

        if (aExpected.isObject() && aActual.isTextual() && isReferenceField(aField)) {
            return isStringReference(aActual, aExpected);
        }

        if (aExpected.isObject() && aActual.isObject()) {
            return equivalentObjects(aExpected, aActual);
        }

        return aExpected.equals(aActual);
    }

    /**
     * Checks whether two date strings are equivalent.
     *
     * @param aExpected The expected date string
     * @param aActual The actual date string
     * @return {@code true} if the dates are equivalent
     */
    private static boolean equivalentDates(final String aExpected, final String aActual) {
        if (aExpected.equals(aActual)) {
            return true;
        }

        try {
            return OffsetDateTime.parse(aExpected).isEqual(OffsetDateTime.parse(aActual));
        } catch (final DateTimeParseException details) {
            return false;
        }
    }

    /**
     * Compares object fields while allowing an omitted default media-fragment specification URI.
     *
     * @param aExpected The expected object
     * @param aActual The actual object
     * @return {@code true} if the objects are equivalent
     */
    private static boolean equivalentObjects(final JsonNode aExpected, final JsonNode aActual) {
        final Iterator<Map.Entry<String, JsonNode>> expectedFields = aExpected.fields();

        while (expectedFields.hasNext()) {
            final Map.Entry<String, JsonNode> field = expectedFields.next();
            final JsonNode other = aActual.get(field.getKey());

            if (other == null) {
                if (!isDefaultConformsTo(field.getKey(), aExpected, aActual) &&
                        !isEmptyArrayOrAbsent(field.getKey(), field.getValue())) {
                    return false;
                }
            } else if (!equivalent(field.getValue(), other, field.getKey())) {
                return false;
            }
        }

        final Iterator<Map.Entry<String, JsonNode>> actualFields = aActual.fields();

        while (actualFields.hasNext()) {
            final Map.Entry<String, JsonNode> field = actualFields.next();

            if (aExpected.get(field.getKey()) == null &&
                    !isDefaultConformsTo(field.getKey(), aActual, aExpected) &&
                    !isEmptyArrayOrAbsent(field.getKey(), field.getValue())) {
                return false;
            }
        }

        return true;
    }

    /**
     * Checks whether a field allows an empty array to be equivalent to being absent.
     *
     * @param aField The field being compared
     * @param aNode The node that is present
     * @return {@code true} if the field is allowed and the node is an empty array
     */
    private static boolean isEmptyArrayOrAbsent(final String aField, final JsonNode aNode) {
        return EMPTY_ARRAY_OR_ABSENT.contains(aField) && aNode.isArray() && aNode.size() == 0;
    }

    /**
     * Checks for the omitted default {@code conformsTo} value on a FragmentSelector.
     *
     * @param aField The field being compared
     * @param aPresent The object containing the field
     * @param aMissing The object without the field
     * @return {@code true} if this is the known omitted default
     */
    private static boolean isDefaultConformsTo(final String aField, final JsonNode aPresent, final JsonNode aMissing) {
        final JsonNode conformsTo = aPresent.get(JsonKeys.CONFORMS_TO);
        final JsonNode presentType = aPresent.get(TYPE);
        final JsonNode missingType = aMissing.get(TYPE);
        final String specUri = MediaFragmentSelector.MEDIA_FRAGMENT_SPECIFICATION_URI.toString();

        if (!JsonKeys.CONFORMS_TO.equals(aField) || conformsTo == null || !conformsTo.isTextual()) {
            return false;
        }

        if (!specUri.equals(conformsTo.asText()) || presentType == null || missingType == null) {
            return false;
        }

        return FRAGMENT_SELECTOR.equals(presentType.asText()) && FRAGMENT_SELECTOR.equals(missingType.asText()) &&
                aMissing.get(JsonKeys.CONFORMS_TO) == null;
    }

    /**
     * Checks whether a field permits string-to-reference equivalence.
     *
     * @param aField The containing field
     * @return {@code true} for {@code first} and {@code last}
     */
    private static boolean isReferenceField(final String aField) {
        return JsonKeys.FIRST.equals(aField) || JsonKeys.LAST.equals(aField) || JsonKeys.NEXT.equals(aField) ||
                JsonKeys.PREV.equals(aField);
    }

    /**
     * Checks whether a text URI matches a reference object containing only its ID and type.
     *
     * @param aText The URI text
     * @param aReference The reference object
     * @return {@code true} if the reference has the same ID and no other fields
     */
    private static boolean isStringReference(final JsonNode aText, final JsonNode aReference) {
        final JsonNode id = aReference.get(JsonKeys.ID);
        final JsonNode type = aReference.get(TYPE);

        if (aReference.size() != 2 || id == null || !id.isTextual()) {
            return false;
        }

        return aText.equals(id) && type != null && type.isTextual();
    }
}
