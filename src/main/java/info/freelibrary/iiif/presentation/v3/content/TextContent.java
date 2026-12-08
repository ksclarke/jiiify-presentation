
package info.freelibrary.iiif.presentation.v3.content;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.BehaviorList;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ResourceBehavior;

import java.util.ArrayList;
import java.util.List;

/**
 * Text content that can be associated with an annotation or used as a thumbnail.
 */
public class TextContent extends AbstractContentResource<TextContent> implements AnnotatedContentResource<TextContent> {

    /**
     * Creates a text content resource.
     *
     * @param aID An text content resource ID
     */
    public TextContent(final String aID) {
        super(ResourceTypes.TEXT, aID, false, ResourceBehavior.class, null);
    }

    /**
     * Copy constructor for text content.
     *
     * @param aTextContent The text content to copy
     */
    public TextContent(final TextContent aTextContent) {
        this(aTextContent.getID());

        myLanguages = new ArrayList<>(aTextContent.getLanguages());
        aTextContent.getFormat().ifPresent(format -> myFormat = format);
        setBehaviors(aTextContent.getBehaviors());

        super.copyTo(aTextContent);
    }

    @Override
    public TextContent copy() {
        return new TextContent(this);
    }

    @Override
    public final TextContent setBehaviors(final Behavior... aBehaviorArray) {
        return setBehaviors(new BehaviorList(ResourceBehavior.class, aBehaviorArray));
    }

    @Override
    public final TextContent setBehaviors(final List<Behavior> aBehaviorList) {
        final TextContent textContent;

        if (aBehaviorList instanceof final BehaviorList behaviorList) {
            behaviorList.checkType(ResourceBehavior.class, getClass());
            textContent = super.setBehaviors(behaviorList);
        } else {
            textContent = super.setBehaviors(new BehaviorList(ResourceBehavior.class, aBehaviorList));
        }

        return textContent;
    }
}
