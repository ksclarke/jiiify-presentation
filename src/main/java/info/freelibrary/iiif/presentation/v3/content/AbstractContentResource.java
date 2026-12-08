
package info.freelibrary.iiif.presentation.v3.content;

import static info.freelibrary.util.Constants.*;

import info.freelibrary.iiif.presentation.v3.AbstractResource;
import info.freelibrary.iiif.presentation.v3.AnnotationPage;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.Localized;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;
import info.freelibrary.util.ListUtils;
import info.freelibrary.util.warnings.JDK;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * An abstract content resource class that specific content types can extend.
 *
 * @param <T> The concrete content resource type
 */
public abstract class AbstractContentResource<T extends AbstractContentResource<T>> extends AbstractResource<T>
        implements ContentResource<T>, Localized<T> {

    /** The content resource's media type. */
    protected MediaType myFormat;

    /** The content resource's languages. */
    protected List<String> myLanguages;

    /** The content resource's Web annotations. */
    private List<AnnotationPage<WebAnnotation>> myAnnotations;

    /**
     * Creates a content resource.
     *
     * @param aType The type of resource
     * @param aBehaviorClass A class of behavior for this resource
     */
    protected AbstractContentResource(final String aType, final Class<? extends Behavior> aBehaviorClass) {
        super(aType, aBehaviorClass);
    }

    /**
     * Creates a content resource.
     *
     * @param aType The type of resource
     * @param aID The resource ID
     * @param aHttpsID Whether the resource ID should be HTTPS
     * @param aBehaviorClass A class of behavior for this resource
     * @param aMediaTypeHint An optional hint as to the class of media type should be used
     */
    protected AbstractContentResource(final String aType, final String aID, final boolean aHttpsID,
            final Class<? extends Behavior> aBehaviorClass, final String aMediaTypeHint) {
        super(aType, aID, aHttpsID, aBehaviorClass);

        myFormat = aMediaTypeHint != null ? MediaType.parse(aID, aMediaTypeHint).orElse(null)
                : MediaType.parse(aID).orElse(null);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean equals(final Object aObject) {
        final AbstractContentResource<T> other;

        if (this == aObject) {
            return true;
        }

        if (aObject == null || getClass() != aObject.getClass()) {
            return false;
        }

        other = (AbstractContentResource<T>) aObject;

        return Objects.equals(myFormat, other.myFormat) && ListUtils.equals(myAnnotations, other.myAnnotations) &&
                ListUtils.equals(myLanguages, other.myLanguages) && super.equals(other);
    }

    /**
     * Gets the content resource's annotations.
     *
     * @return The content resource's annotations
     */
    public List<AnnotationPage<WebAnnotation>> getAnnotations() {
        if (myAnnotations == null) {
            myAnnotations = new ArrayList<>();
        }

        return myAnnotations;
    }

    /**
     * Gets the media type format of the content resource.
     *
     * @return The media type format of the content resource
     */
    @Override
    public Optional<MediaType> getFormat() {
        return Optional.ofNullable(myFormat);
    }

    /**
     * Gets the content resource's languages.
     *
     * @return A list of languages
     */
    @Override
    public List<String> getLanguages() {
        if (myLanguages == null) {
            myLanguages = new ArrayList<>();
        }

        return myLanguages;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), myFormat, myAnnotations, myLanguages);
    }

    /**
     * Sets the content resource's annotation pages from an array.
     *
     * @param aAnnotationArray An array of annotation pages
     * @return The content resource
     */
    @SafeVarargs
    public final T setAnnotations(final AnnotationPage<WebAnnotation>... aAnnotationArray) {
        return setAnnotations(Arrays.asList(aAnnotationArray));
    }

    /**
     * Sets the content resource's annotations.
     *
     * @param aAnnotationList A list of annotation pages
     * @return The content resource
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setAnnotations(final List<AnnotationPage<WebAnnotation>> aAnnotationList) {
        final List<AnnotationPage<WebAnnotation>> annotations = getAnnotations();

        Objects.requireNonNull(aAnnotationList);
        annotations.clear();
        annotations.addAll(aAnnotationList);

        return (T) this;
    }

    /**
     * Clears the content resource's format.
     *
     * @return This content resource
     */
    @SuppressWarnings({ JDK.UNCHECKED, "PMD.NullAssignment" })
    public T clearFormat() {
        myFormat = null;
        return (T) this;
    }

    /**
     * A non-public way to set the format from a media type.
     *
     * @param aMediaType A media type
     * @return This content resource
     */
    @Override
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setFormat(final MediaType aMediaType) {
        myFormat = Objects.requireNonNull(aMediaType);
        return (T) this;
    }

}
