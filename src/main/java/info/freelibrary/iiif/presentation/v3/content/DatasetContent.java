
package info.freelibrary.iiif.presentation.v3.content;

import info.freelibrary.iiif.presentation.v3.ResourceTypes;
import info.freelibrary.iiif.presentation.v3.properties.Behavior;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.BehaviorList;
import info.freelibrary.iiif.presentation.v3.properties.behaviors.ResourceBehavior;

import java.util.ArrayList;
import java.util.List;

/**
 * Dataset content that can be associated with an annotation or set as a thumbnail.
 */
public class DatasetContent extends AbstractContentResource<DatasetContent>
        implements AnnotatedContentResource<DatasetContent> {

    /**
     * Creates a dataset content resource from the supplied ID.
     *
     * @param aID A dataset content ID
     */
    public DatasetContent(final String aID) {
        super(ResourceTypes.DATASET, aID, false, ResourceBehavior.class, null);
    }

    /**
     * Creates a dataset content resource from another dataset content resource.
     *
     * @param aDatasetContent Another dataset content resource
     */
    public DatasetContent(final DatasetContent aDatasetContent) {
        this(aDatasetContent.getID());

        myLanguages = new ArrayList<>(aDatasetContent.getLanguages());
        aDatasetContent.getFormat().ifPresent(format -> myFormat = format);
        setBehaviors(aDatasetContent.getBehaviors());

        super.copyTo(aDatasetContent);
    }

    @Override
    public DatasetContent copy() {
        return new DatasetContent(this);
    }

    @Override
    public final DatasetContent setBehaviors(final Behavior... aBehaviorArray) {
        return setBehaviors(new BehaviorList(ResourceBehavior.class, aBehaviorArray));
    }

    @Override
    public final DatasetContent setBehaviors(final List<Behavior> aBehaviorList) {
        final DatasetContent datasetContent;

        if (aBehaviorList instanceof final BehaviorList behaviorList) {
            behaviorList.checkType(ResourceBehavior.class, getClass());
            datasetContent = super.setBehaviors(behaviorList);
        } else {
            datasetContent = super.setBehaviors(new BehaviorList(ResourceBehavior.class, aBehaviorList));
        }

        return datasetContent;
    }
}
