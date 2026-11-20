
package info.freelibrary.iiif.presentation.v3;

import static java.util.stream.Collectors.toCollection;

import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.type.TypeFactory;
import info.freelibrary.iiif.presentation.v3.annotation.AbstractCanvasAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.PaintingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.Purpose;
import info.freelibrary.iiif.presentation.v3.annotation.SupplementingAnnotation;
import info.freelibrary.iiif.presentation.v3.annotation.WebAnnotation;
import info.freelibrary.iiif.presentation.v3.content.ContentResource;
import info.freelibrary.iiif.presentation.v3.content.SpatialContentResource;
import info.freelibrary.iiif.presentation.v3.content.TemporalContentResource;
import info.freelibrary.iiif.presentation.v3.id.Minter;
import info.freelibrary.iiif.presentation.v3.id.MintingException;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.BehaviorList;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.CanvasBehavior;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.InvalidBehaviorException;
import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector;
import info.freelibrary.iiif.presentation.v3.properties.selectors.SelectorOutOfBoundsException;
import info.freelibrary.iiif.presentation.v3.utils.JSON;
import info.freelibrary.iiif.presentation.v3.utils.JsonKeys;
import info.freelibrary.iiif.presentation.v3.utils.MessageCodes;
import info.freelibrary.util.Constants;
import info.freelibrary.util.Logger;
import info.freelibrary.util.LoggerFactory;
import info.freelibrary.util.warnings.JDK;
import info.freelibrary.util.warnings.PMD;
import info.freelibrary.util.warnings.Sonar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A virtual container that represents a page or view and has content resources associated with it or with parts of it.
 * The canvas provides a frame of reference for the layout of the content. The concept of a canvas is borrowed from
 * standards like PDF and HTML, or applications like Photoshop and Powerpoint, where the display starts from a blank
 * canvas and images, text and other resources are &quot;painted&quot; on to it.
 */
@SuppressWarnings({ PMD.GOD_CLASS, PMD.EXCESSIVE_IMPORTS, PMD.CYCLOMATIC_COMPLEXITY, PMD.TOO_MANY_METHODS,
    PMD.COUPLING_BETWEEN_OBJECTS })
@JsonPropertyOrder({ JsonKeys.ID, JsonKeys.TYPE, JsonKeys.LABEL, JsonKeys.HEIGHT, JsonKeys.WIDTH, JsonKeys.DURATION,
    JsonKeys.THUMBNAIL, JsonKeys.PLACEHOLDER_CANVAS, JsonKeys.ACCOMPANYING_CANVAS, JsonKeys.METADATA, JsonKeys.ITEMS,
    JsonKeys.ANNOTATIONS })
public abstract class AbstractCanvas<T extends AbstractCanvas<T>> extends NavigableResource<T> {

    /** The abstract canvas' logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractCanvas.class, MessageCodes.BUNDLE);

    /** A spatial constant. */
    private static final String SPATIAL = "spatial";

    /** A temporal constant. */
    private static final String TEMPORAL = "temporal";

    /** A zero (non-existent) duration. */
    private static final float ZERO_DURATION = 0.0f;

    /** The canvas' duration. */
    private float myDuration;

    /** The canvas' height. */
    private int myHeight;

    /** The canvas' optional minter. */
    private Minter myMinter;

    /** The painting annotations on the canvas. */
    private List<AnnotationPage<PaintingAnnotation>> myPaintingPageList;

    /** The supplementing annotations on the canvas. */
    private List<AnnotationPage<SupplementingAnnotation>> mySupplementingPageList;

    /** The canvas' other canvases (other than painting or supplementing). */
    private List<AnnotationPage<WebAnnotation>> myWebAnnotations;

    /** The canvas' width. */
    private int myWidth;

    /**
     * Creates a new canvas.
     */
    protected AbstractCanvas() {
        super(ResourceTypes.CANVAS, CanvasBehavior.class);
    }

    /**
     * Creates a new canvas, using a minter to create its ID.
     *
     * @param aMinter An ID minter
     */
    protected AbstractCanvas(final Minter aMinter) {
        super(ResourceTypes.CANVAS, aMinter.getCanvasID(), CanvasBehavior.class);
        myMinter = aMinter;
    }

    /**
     * Creates a new canvas, using the supplied minter to create the ID.
     *
     * @param aMinter A minter to use to create the canvas ID
     * @param aLabel A canvas label
     */
    protected AbstractCanvas(final Minter aMinter, final Label aLabel) {
        super(ResourceTypes.CANVAS, aMinter.getCanvasID(), aLabel, CanvasBehavior.class);
        myMinter = aMinter;
    }

    /**
     * Creates a new canvas.
     *
     * @param aID A canvas ID
     */
    protected AbstractCanvas(final String aID) {
        super(ResourceTypes.CANVAS, aID, CanvasBehavior.class);
    }

    /**
     * Creates a new canvas.
     *
     * @param aID A canvas ID
     * @param aLabel A canvas label
     */
    protected AbstractCanvas(final String aID, final Label aLabel) {
        super(ResourceTypes.CANVAS, aID, aLabel, CanvasBehavior.class);
    }

    /**
     * Creates a new canvas.
     *
     * @param aCanvas Another canvas to copy properties from
     */
    protected AbstractCanvas(final AbstractCanvas<T> aCanvas) {
        super(aCanvas);
        aCanvas.copyTo(this);
    }

    /**
     * Copies the properties of another canvas to this one.
     *
     * @param aCanvas The canvas to copy from
     */
    protected void copyTo(final AbstractCanvas<T> aCanvas) {
        super.copyTo(aCanvas);

        aCanvas.myDuration = myDuration;
        aCanvas.myHeight = myHeight;
        aCanvas.myWidth = myWidth;

        if (myWebAnnotations != null) {
            aCanvas.myWebAnnotations =
                    myWebAnnotations.stream().map(AnnotationPage::copy).collect(toCollection(ArrayList::new));
        }

        if (myPaintingPageList != null) {
            aCanvas.myPaintingPageList =
                    myPaintingPageList.stream().map(AnnotationPage::copy).collect(toCollection(ArrayList::new));
        }

        if (mySupplementingPageList != null) {
            aCanvas.mySupplementingPageList =
                    mySupplementingPageList.stream().map(AnnotationPage::copy).collect(toCollection(ArrayList::new));
        }

        aCanvas.myMinter = myMinter;
    }

    @Override
    @SuppressWarnings(JDK.UNCHECKED)
    public boolean equals(final Object aObject) {
        final AbstractCanvas<T> other;

        if (this == aObject) {
            return true;
        }

        if (aObject == null || getClass() != aObject.getClass()) {
            return false;
        }

        other = (AbstractCanvas<T>) aObject;

        return Objects.equals(myDuration, other.myDuration) && Objects.equals(myHeight, other.myHeight) &&
                Objects.equals(myWidth, other.myWidth) && Objects.equals(myWebAnnotations, other.myWebAnnotations) &&
                Objects.equals(myPaintingPageList, other.myPaintingPageList) &&
                Objects.equals(mySupplementingPageList, other.mySupplementingPageList) && super.equals(other);
    }

    /**
     * Gets the duration of the canvas.
     *
     * @return The duration of the canvas
     */
    @JsonGetter(JsonKeys.DURATION)
    @JsonInclude(Include.NON_DEFAULT)
    public float getDuration() {
        return myDuration;
    }

    /**
     * Sets the canvas duration.
     *
     * @param aDuration A canvas duration
     * @return The canvas
     */
    @JsonSetter(JsonKeys.DURATION)
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setDuration(final Number aDuration) {
        myDuration = convertToFinitePositiveFloat(aDuration);
        return (T) this;
    }

    /**
     * Gets the height of the canvas.
     *
     * @return The height of the canvas
     */
    @JsonGetter(JsonKeys.HEIGHT)
    @JsonInclude(Include.NON_DEFAULT)
    public int getHeight() {
        return myHeight;
    }

    /**
     * Sets the height of the canvas.
     *
     * @param aHeight The desired height of the canvas
     * @return The canvas
     */
    @JsonSetter(JsonKeys.HEIGHT)
    private AbstractCanvas<T> setHeight(final int aHeight) {
        myHeight = aHeight;
        return this;
    }

    /**
     * Gets the canvas' minter, if there is one.
     *
     * @return An optional minter
     */
    @JsonIgnore
    public Optional<Minter> getMinter() {
        return Optional.ofNullable(myMinter);
    }

    /**
     * Sets the canvas' minter.
     *
     * @param aMinter An ID minter
     * @return This canvas
     */
    @JsonIgnore
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setMinter(final Minter aMinter) {
        myMinter = Objects.requireNonNull(aMinter);
        return (T) this;
    }

    /**
     * Gets the canvas' annotation pages for painting annotations.
     *
     * @return The canvas' annotation pages for painting annotations
     */
    @JsonGetter(JsonKeys.ITEMS)
    @JsonInclude(Include.NON_EMPTY)
    public List<AnnotationPage<PaintingAnnotation>> getPaintingPages() {
        if (myPaintingPageList == null) {
            myPaintingPageList = new ArrayList<>();
        }

        return myPaintingPageList;
    }

    /**
     * Sets the canvas' painting pages.
     *
     * @param aPageArray An array of painting pages
     * @return The canvas
     */
    @SafeVarargs
    @JsonIgnore
    @SuppressWarnings({ JDK.UNCHECKED })
    public final T setPaintingPages(final AnnotationPage<PaintingAnnotation>... aPageArray) {
        if (myPaintingPageList != null) {
            myPaintingPageList.clear();
        }

        getPaintingPages().addAll(Arrays.asList(aPageArray));
        return (T) this;
    }

    /**
     * Sets the canvas' painting pages.
     *
     * @param aPageList A list of painting pages
     * @return The canvas
     */
    @JsonSetter(JsonKeys.ITEMS)
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setPaintingPages(final List<AnnotationPage<PaintingAnnotation>> aPageList) {
        if (myPaintingPageList != null) {
            myPaintingPageList.clear();
        }

        getPaintingPages().addAll(aPageList);
        return (T) this;
    }

    /**
     * Gets the canvas' annotation pages for non-painting annotations.
     *
     * @return The canvas' non-painting annotation pages
     */
    @JsonIgnore
    public List<AnnotationPage<SupplementingAnnotation>> getSupplementingPages() {
        if (mySupplementingPageList == null) {
            mySupplementingPageList = new ArrayList<>();
        }

        return mySupplementingPageList;
    }

    /**
     * Sets the canvas' supplementing pages.
     *
     * @param aPageArray An array of supplementing pages
     * @return The canvas
     */
    @SafeVarargs
    @JsonIgnore
    @SuppressWarnings({ JDK.UNCHECKED })
    public final T setSupplementingPages(final AnnotationPage<SupplementingAnnotation>... aPageArray) {
        if (mySupplementingPageList != null) {
            mySupplementingPageList.clear();
        }

        getSupplementingPages().addAll(Arrays.asList(aPageArray));
        return (T) this;
    }

    /**
     * Sets the canvas' supplementing pages.
     *
     * @param aPageList A list of supplementing pages
     * @return The canvas
     */
    @JsonIgnore
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setSupplementingPages(final List<AnnotationPage<SupplementingAnnotation>> aPageList) {
        if (mySupplementingPageList != null) {
            mySupplementingPageList.clear();
        }

        getSupplementingPages().addAll(aPageList);
        return (T) this;
    }

    /**
     * Gets the canvas' annotation pages that aren't related to painting.
     *
     * @return The canvas' non-painting annotation pages
     */
    @JsonIgnore
    public List<AnnotationPage<WebAnnotation>> getWebAnnotations() {
        if (myWebAnnotations == null) {
            myWebAnnotations = new ArrayList<>();
        }

        return myWebAnnotations;
    }

    /**
     * Sets the canvas' annotation pages from an array.
     *
     * @param aAnnotationArray An array of annotation pages
     * @return The canvas
     */
    @JsonIgnore
    @SafeVarargs
    public final T setWebAnnotations(final AnnotationPage<WebAnnotation>... aAnnotationArray) {
        return setWebAnnotations(Arrays.asList(aAnnotationArray));
    }

    /**
     * Sets the canvas annotation pages from a list.
     *
     * @param aAnnotationList A list of annotation pages
     * @return The canvas
     */
    @JsonIgnore
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setWebAnnotations(final List<AnnotationPage<WebAnnotation>> aAnnotationList) {
        final List<AnnotationPage<WebAnnotation>> annotations = getWebAnnotations();

        Objects.requireNonNull(aAnnotationList);
        annotations.clear();
        annotations.addAll(aAnnotationList);

        return (T) this;
    }

    /**
     * Gets the width of the canvas.
     *
     * @return The width of the canvas
     */
    @JsonGetter(JsonKeys.WIDTH)
    @JsonInclude(Include.NON_DEFAULT)
    public int getWidth() {
        return myWidth;
    }

    /**
     * Sets the width of the canvas.
     *
     * @param aWidth The desired width of the canvas
     * @return The canvas
     */
    @JsonSetter(JsonKeys.WIDTH)
    private AbstractCanvas<T> setWidth(final int aWidth) {
        myWidth = aWidth;
        return this;
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), myDuration, myHeight, myWidth, myWebAnnotations, myPaintingPageList,
                mySupplementingPageList);
    }

    /**
     * Sets the canvas' behaviors.
     *
     * @param aBehaviorArray An array of behaviors
     * @return The canvas
     */
    @Override
    @JsonIgnore
    public T setBehaviors(final Behavior... aBehaviorArray) {
        return setBehaviors(new BehaviorList(CanvasBehavior.class, aBehaviorArray));
    }

    /**
     * Sets the canvas' behaviors.
     *
     * @param aBehaviorList A list of behaviors
     * @return The canvas
     * @throws InvalidBehaviorException If the supplied behaviors are not valid for a canvas resource
     */
    @Override
    @JsonIgnore
    public T setBehaviors(final List<Behavior> aBehaviorList) {
        final T canvas;

        if (aBehaviorList instanceof final BehaviorList behaviorList) {
            behaviorList.checkType(CanvasBehavior.class, getClass());
            canvas = super.setBehaviors(behaviorList);
        } else {
            canvas = super.setBehaviors(new BehaviorList(CanvasBehavior.class, aBehaviorList));
        }

        return canvas;
    }

    /**
     * Sets the width and height of the canvas.
     *
     * @param aWidth A canvas width
     * @param aHeight A canvas height
     * @return The canvas
     * @throws IllegalArgumentException If the supplied width or height isn't valid
     */
    @JsonIgnore
    @SuppressWarnings({ JDK.UNCHECKED })
    public T setWidthHeight(final int aWidth, final int aHeight) {
        if (aWidth <= 0 || aHeight <= 0) {
            throw new IllegalArgumentException(LOGGER.getMessage(MessageCodes.JPA_011, aWidth, aHeight));
        }

        myWidth = aWidth;
        myHeight = aHeight;

        return (T) this;
    }

    /**
     * Paints a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas was
     * not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas
     * @param aCanvas A canvas
     * @param aChoice Whether the content resource are painted on the canvas as a choice
     * @param aContentArray An array of content resources
     * @return The canvas
     * @throws MintingException If the canvas was created without a minter
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    protected final <C extends CanvasResource<C>> T paint(final CanvasResource<C> aCanvas, final boolean aChoice,
            final ContentResource<?>... aContentArray) {
        final PaintingAnnotation annotation = new PaintingAnnotation(getMinter(MessageCodes.JPA_143), aCanvas);
        final AnnotationPage<PaintingAnnotation> page;
        final int pageCount;

        annotation.setChoice(aChoice);

        for (final ContentResource<?> content : aContentArray) {
            if (canFrame(content)) {
                annotation.getBody().add(content);
            }
        }

        pageCount = getPaintingPages().size();

        if (pageCount == 0) {
            page = new AnnotationPage<>(myMinter.getAnnotationPageID(aCanvas));
            getPaintingPages().add(page);
        } else {
            page = getPaintingPages().get(pageCount - 1);
        }

        page.getAnnotations().add(annotation);

        return (T) this;
    }

    /**
     * Paints a canvas that has been initialized with a minter, with the supplied content resources. If the canvas was
     * not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas
     * @param aCanvas A canvas
     * @param aChoice Whether the content resources are painted on the canvas as a choice
     * @param aContentList A list of content resources
     * @return The canvas
     * @throws ContentOutOfBoundsException If the painted content is out of bounds of the canvas
     * @throws MintingException If the canvas was created without a minter
     */
    protected final <C extends CanvasResource<C>> T paint(final CanvasResource<C> aCanvas, final boolean aChoice,
            final List<ContentResource<?>> aContentList) {
        return paint(aCanvas, aChoice, aContentList.toArray(new ContentResource[0]));
    }

    /**
     * Paints a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas was
     * not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas
     * @param aCanvas A canvas
     * @param aCanvasRegion A canvas region
     * @param aChoice Whether the content resources are painted on the canvas as a choice
     * @param aContentArray An array of content resources
     * @return The canvas
     * @throws ContentOutOfBoundsException If the painted content is out of bounds of the canvas
     * @throws SelectorOutOfBoundsException If the supplied selector is out of bounds of the canvas
     * @throws MintingException If the canvas was created without a minter
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    protected final <C extends CanvasResource<C>> T paint(final CanvasResource<C> aCanvas,
            final MediaFragmentSelector aCanvasRegion, final boolean aChoice,
            final ContentResource<?>... aContentArray) {
        final PaintingAnnotation anno = new PaintingAnnotation(getMinter(MessageCodes.JPA_143), aCanvas, aCanvasRegion);
        final AnnotationPage<PaintingAnnotation> page;
        final int pageCount;

        anno.setChoice(aChoice);

        for (final ContentResource<?> content : aContentArray) {
            if (canFrame(content, aCanvasRegion)) {
                anno.getBody().add(content);
            }
        }

        pageCount = getPaintingPages().size();

        if (pageCount == 0) {
            page = new AnnotationPage<>(myMinter.getAnnotationPageID(aCanvas));
            getPaintingPages().add(page);
        } else {
            page = getPaintingPages().get(pageCount - 1);
        }

        page.getAnnotations().add(anno);

        return (T) this;
    }

    /**
     * Paints a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas was
     * not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas
     * @param aCanvas A canvas
     * @param aCanvasRegion A canvas region
     * @param aChoice Whether the content resource are painted on the canvas as a choice
     * @param aContentList A list of content resources
     * @return The canvas
     * @throws ContentOutOfBoundsException If the painted content is out of bounds of the canvas
     * @throws SelectorOutOfBoundsException If the supplied selector is out of bounds of the canvas
     * @throws MintingException If the canvas was created without a minter
     */
    protected final <C extends CanvasResource<C>> T paint(final CanvasResource<C> aCanvas,
            final MediaFragmentSelector aCanvasRegion, final boolean aChoice,
            final List<ContentResource<?>> aContentList) {
        return paint(aCanvas, aCanvasRegion, aChoice, aContentList.toArray(new ContentResource[0]));
    }

    /**
     * Supplements a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas
     * was not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas resource
     * @param aCanvas A canvas
     * @param aChoice Whether content resources on the canvas use a choice
     * @param aContentArray An array of content resources
     * @return This canvas
     * @throws MintingException If the canvas was created without a minter
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    protected final <C extends CanvasResource<C>> T supplement(final CanvasResource<C> aCanvas, final boolean aChoice,
            final ContentResource<?>... aContentArray) {
        final SupplementingAnnotation annotation =
                new SupplementingAnnotation(getMinter(MessageCodes.JPA_144).getAnnotationID(), aCanvas);
        final List<ContentResource<?>> resources = new ArrayList<>();
        final int pageCount = getSupplementingPages().size();
        final AnnotationPage<SupplementingAnnotation> page;

        Collections.addAll(resources, aContentArray);

        annotation.setChoice(aChoice).getBody().addAll(resources);

        if (pageCount == 0) {
            page = new AnnotationPage<>(myMinter.getAnnotationPageID(aCanvas));
            getSupplementingPages().add(page);
        } else {
            page = getSupplementingPages().get(pageCount - 1);
        }

        page.getAnnotations().add(annotation);

        return (T) this;
    }

    /**
     * Supplements a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas
     * was not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas resource
     * @param aCanvas A canvas
     * @param aChoice Whether content resources on the canvas use a choice
     * @param aContentList A list of content resources
     * @return This canvas
     * @throws MintingException If the canvas was created without a minter
     */
    protected final <C extends CanvasResource<C>> T supplement(final CanvasResource<C> aCanvas, final boolean aChoice,
            final List<ContentResource<?>> aContentList) {
        return supplement(aCanvas, aChoice, aContentList.toArray(new ContentResource[0]));
    }

    /**
     * Supplements a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas
     * was not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas resource
     * @param aCanvas A canvas
     * @param aCanvasRegion A canvas region
     * @param aChoice Whether content resources on the canvas use a choice
     * @param aContentArray An array of content resources
     * @return This canvas
     * @throws SelectorOutOfBoundsException If the canvas region is out of bounds
     * @throws MintingException If the canvas was created without a minter
     */
    @SuppressWarnings({ JDK.UNCHECKED })
    protected final <C extends CanvasResource<C>> T supplement(final CanvasResource<C> aCanvas,
            final MediaFragmentSelector aCanvasRegion, final boolean aChoice,
            final ContentResource<?>... aContentArray) {
        final SupplementingAnnotation annotation =
                new SupplementingAnnotation(getMinter(MessageCodes.JPA_144).getAnnotationID(), aCanvas, aCanvasRegion);
        final List<ContentResource<?>> resources = new ArrayList<>();
        final int pageCount = getSupplementingPages().size();
        final AnnotationPage<SupplementingAnnotation> page;

        Collections.addAll(resources, aContentArray);

        getCanvasFragment(aCanvasRegion); // Check that the canvas region is valid by absence of exceptions
        annotation.setChoice(aChoice).getBody().addAll(resources);

        if (pageCount == 0) {
            page = new AnnotationPage<>(myMinter.getAnnotationPageID(aCanvas));
            getSupplementingPages().add(page);
        } else {
            page = getSupplementingPages().get(pageCount - 1);
        }

        page.getAnnotations().add(annotation);

        return (T) this;
    }

    /**
     * Supplements a canvas, that has been initialized with a minter, with the supplied content resources. If the canvas
     * was not initialized with a minter, a {@code MintingException} is thrown.
     *
     * @param <C> A type of canvas resource
     * @param aCanvas A canvas
     * @param aCanvasRegion A canvas region
     * @param aChoice Whether content resources on the canvas use a choice
     * @param aContentList A list of content resources
     * @return This canvas
     * @throws SelectorOutOfBoundsException If the canvas region is out of bounds
     * @throws MintingException If the canvas was created without a minter
     */
    protected final <C extends CanvasResource<C>> T supplement(final CanvasResource<C> aCanvas,
            final MediaFragmentSelector aCanvasRegion, final boolean aChoice,
            final List<ContentResource<?>> aContentList) {
        return supplement(aCanvas, aCanvasRegion, aChoice, aContentList.toArray(new ContentResource[0]));
    }

    /**
     * Checks if a content resource can "fit" on this canvas.
     *
     * @param aContent A content resource
     * @return <code>true</code> if the content resource fits within the bounds of the canvas
     * @throws ContentOutOfBoundsException If the content resource doesn't fit
     */
    boolean canFrame(final ContentResource<?> aContent) {
        if (aContent instanceof final SpatialContentResource<?> spatialPainting) {
            if (myWidth == 0 || myHeight == 0) {
                final ContentOutOfBoundsException details =
                        new ContentOutOfBoundsException(MessageCodes.JPA_059, aContent.getID(), SPATIAL, getID());
                LOGGER.trace(details.getMessage());
            }

            if (getWidth() < spatialPainting.getWidth() || getHeight() < spatialPainting.getHeight()) {
                // Cookbook entry says content larger than the canvas will be scaled down to fit, so now we just
                // trace the occurrence (cf. https://iiif.io/api/cookbook/recipe/0004-canvas-size/)
                final ContentOutOfBoundsException err = new ContentOutOfBoundsException(MessageCodes.JPA_173,
                        spatialPainting.getWidth(), spatialPainting.getHeight(), getWidth(), getHeight());
                LOGGER.trace(err.getMessage());

            }
        }

        if (aContent instanceof final TemporalContentResource<?> temporalPainting) {
            if (myDuration == ZERO_DURATION) {
                final ContentOutOfBoundsException details =
                        new ContentOutOfBoundsException(MessageCodes.JPA_059, aContent.getID(), TEMPORAL, getID());
                LOGGER.trace(details.getMessage());
            }

            if (getDuration() < temporalPainting.getDuration()) {
                // We'll assume duration is intended to work the same way as width and height
                final ContentOutOfBoundsException details =
                        new ContentOutOfBoundsException(MessageCodes.JPA_060, aContent.getID(), TEMPORAL, getID());
                LOGGER.warn(details.getMessage());
            }
        }

        return true;
    }

    /**
     * Checks if a content resource can "fit" on a fragment of this canvas.
     *
     * @param aContent A content resource
     * @param aCanvasRegion A {@link MediaFragmentSelector} identifying a fragment of this canvas
     * @return <code>true</code> if the content resource fits within the bounds of the canvas fragment identified by the
     *         given {@link MediaFragmentSelector}
     * @throws ContentOutOfBoundsException If the content resource won't fit
     * @throws SelectorOutOfBoundsException If the canvas fragment doesn't exist
     */
    private boolean canFrame(final ContentResource<?> aContent, final MediaFragmentSelector aCanvasRegion) {
        return getCanvasFragment(aCanvasRegion).canFrame(aContent);
    }

    /**
     * A method used by Jackson for serialization.
     *
     * @return A list of annotation pages
     */
    @JsonGetter(JsonKeys.ANNOTATIONS)
    private List<AnnotationPage<?>> getAnnotations() {
        final List<AnnotationPage<?>> annotations = new ArrayList<>();

        annotations.addAll(getSupplementingPages());
        annotations.addAll(getWebAnnotations());

        return annotations;
    }

    /**
     * A method used by Jackson for deserialization.
     *
     * @param aObject A object used by Jackson to deserialize
     * @return This canvas
     */
    @SuppressWarnings(JDK.UNCHECKED)
    @JsonSetter(JsonKeys.ANNOTATIONS)
    private <A extends Annotation<A>> AbstractCanvas<T> setAnnotations(final Object aObject) {
        final List<AnnotationPage<SupplementingAnnotation>> supplementingPages = getSupplementingPages();
        final List<AnnotationPage<WebAnnotation>> otherAnnotations = getWebAnnotations();
        final List<AnnotationPage<A>> annotationList = getDeserializedPageList(aObject);

        supplementingPages.clear();
        otherAnnotations.clear();

        annotationList.forEach(page -> {
            // Check all the annotations on the page to make sure they are all supplementing annotations
            final List<A> annotations = page.getAnnotations();
            final boolean supplementingAnnotations =
                    annotations.stream().allMatch(SupplementingAnnotation.class::isInstance);

            if (supplementingAnnotations) {
                supplementingPages.add((AnnotationPage<SupplementingAnnotation>) page);
            } else {
                otherAnnotations.add((AnnotationPage<WebAnnotation>) page);
            }
        });

        return this;
    }

    /**
     * Creates a temporary canvas for determining if a content resource can fit on a canvas fragment.
     *
     * @param aCanvasRegion A {@link MediaFragmentSelector} identifying a fragment of this canvas
     * @return A {@link Canvas} representing the fragment
     * @throws SelectorOutOfBoundsException If the canvas fragment identified by the given {@link MediaFragmentSelector}
     *         doesn't exist
     */
    @SuppressWarnings({ PMD.CYCLOMATIC_COMPLEXITY, PMD.COGNITIVE_COMPLEXITY, Sonar.COGNITIVE_COMPLEXITY,
        PMD.AVOID_DEEPLY_NESTED_IF_STMTS })
    private Canvas getCanvasFragment(final MediaFragmentSelector aCanvasRegion) {
        final String canvasID = getID() + Constants.HASH + aCanvasRegion.toString();
        final Canvas canvasFragment = new Canvas(canvasID);
        final double duration;
        final int height;
        final int width;

        if (aCanvasRegion.isSpatial()) {
            // Check for semantic errors according to <https://www.w3.org/TR/media-frags/#error-media>
            if (myWidth == 0 && myHeight == 0) {
                throw new SelectorOutOfBoundsException(MessageCodes.JPA_064, aCanvasRegion.toString(), SPATIAL,
                        getID());
            }

            if (getWidth() < aCanvasRegion.getX() + aCanvasRegion.getWidth() ||
                    getHeight() < aCanvasRegion.getY() + aCanvasRegion.getHeight()) {
                throw new SelectorOutOfBoundsException(MessageCodes.JPA_065, aCanvasRegion.toString(), SPATIAL,
                        getID());
            }

            // Use the selector's spatial dimensions
            width = aCanvasRegion.getWidth();
            height = aCanvasRegion.getHeight();
        } else {
            // Use the canvas' spatial dimensions
            width = getWidth();
            height = getHeight();
        }

        if (aCanvasRegion.isTemporal()) {
            // Check for semantic errors
            if (myDuration == ZERO_DURATION) {
                throw new SelectorOutOfBoundsException(MessageCodes.JPA_064, aCanvasRegion.toString(), TEMPORAL,
                        getID());
            }

            // Cannot start at or beyond the duration of the canvas
            if (getDuration() <= aCanvasRegion.getStart()) {
                throw new SelectorOutOfBoundsException(MessageCodes.JPA_065, aCanvasRegion.toString(), TEMPORAL,
                        getID());
            }

            // If an end is specified, cannot end past the duration of the canvas
            if (aCanvasRegion.hasEnd()) {
                if (getDuration() < aCanvasRegion.getEnd()) {
                    throw new SelectorOutOfBoundsException(MessageCodes.JPA_065, aCanvasRegion.toString(), TEMPORAL,
                            getID());
                }

                // Use the selector's temporal dimension
                duration = aCanvasRegion.getDuration();
            } else {
                // Use the interval from the start of the selector to the end of the canvas as the duration
                duration = getDuration() - aCanvasRegion.getStart();
            }
        } else {
            // Use the canvas' temporal dimensions
            duration = getDuration();
        }

        if (width > 0 && height > 0) {
            canvasFragment.setWidthHeight(width, height);
        }

        if (duration > 0) {
            canvasFragment.setDuration(duration);
        }

        return canvasFragment;
    }

    /**
     * Gets a AnnotationPage from a deserialized Jackson map.
     *
     * @param <A> An annotation type
     * @param aAnnotationPageMap A map representing an AnnotationPage
     * @return An AnnotationPage
     */
    @JsonIgnore
    private <A extends Annotation<A>> AnnotationPage<A> getDeserializedPage(final Map<?, ?> aAnnotationPageMap) {
        final List<?> items = (List<?>) aAnnotationPageMap.get(JsonKeys.ITEMS);
        final TypeFactory typeFactory = JSON.getTypeFactory();
        final JavaType javaType;

        boolean supplementingAnnotations;

        // If there are annotations, we can check whether they are supplementing or "other"
        if (items == null) {
            return JSON.convertValue(aAnnotationPageMap,
                    typeFactory.constructParametricType(AnnotationPage.class, AbstractCanvasAnnotation.class));
        }

        supplementingAnnotations = true;

        for (final Object item : items) {
            final Map<?, ?> annotation = (Map<?, ?>) item;

            if (annotation != null && !Purpose.SUPPLEMENTING.label().equals(annotation.get(JsonKeys.MOTIVATION))) {
                supplementingAnnotations = false;
            }
        }

        // Either supplementing annotation or mixed annotations (which may include supplementing annotations)
        if (supplementingAnnotations) {
            javaType = typeFactory.constructParametricType(AnnotationPage.class, SupplementingAnnotation.class);
        } else {
            javaType = typeFactory.constructParametricType(AnnotationPage.class, Annotation.class);
        }

        return JSON.convertValue(aAnnotationPageMap, javaType);
    }

    /**
     * Gets a list of AnnotationPage(s) from a deserialized Jackson object (which should be a list).
     *
     * @param <A> An annotation type
     * @param aObject An object Jackson has created while deserializing the incoming JSON
     * @return A list of AnnotationPage(s)
     */
    @JsonIgnore
    private <A extends Annotation<A>> List<AnnotationPage<A>> getDeserializedPageList(final Object aObject) {
        final List<AnnotationPage<A>> pageList = new ArrayList<>();

        // Incoming object should be a list of AnnotationPage(s)
        if (aObject instanceof List) {
            // Get each AnnotationPage object from the list and try to deserialize it
            for (final Object pageListObject : (List<?>) aObject) {
                if (pageListObject instanceof Map) {
                    pageList.add(getDeserializedPage((Map<?, ?>) pageListObject));
                } // Just ignore stuff we don't know about(?)
            }
        } // Just ignore stuff we don't know about(?)

        return pageList;
    }

    /**
     * Gets the minter if it's been initialized and throws a {@code MintingException} if it has not been.
     *
     * @param aMessageCode A message code to use if the minter cannot be found
     * @return A minter if the canvas was initialized with a minter
     * @throws MintingException If the canvas' minter has not been initialized
     */
    @JsonIgnore
    private Minter getMinter(final String aMessageCode) {
        if (myMinter == null) {
            throw new MintingException(aMessageCode);
        }

        return myMinter;
    }
}
