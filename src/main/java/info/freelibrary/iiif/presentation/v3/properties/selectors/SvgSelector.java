
package info.freelibrary.iiif.presentation.v3.properties.selectors;

import org.jsoup.nodes.Document;

/**
 * A selector for SVG document. For now, it just uses JSoup's {@code Document} to represent the SVG.
 */
public class SvgSelector implements Selector {

    /** The selector's SVG document. */
    private Document mySvgDocument;

    /**
     * Creates a new SvgSelector from the supplied SVG document.
     *
     * @param anSvgDocument An SVG document
     */
    public SvgSelector(final Document anSvgDocument) {
        mySvgDocument = anSvgDocument;
    }

    /**
     * Creates a new SvgSelector from the supplied SVG selector.
     *
     * @param aSelector An SVG selector
     */
    public SvgSelector(final SvgSelector aSelector) {
        mySvgDocument = aSelector.mySvgDocument.clone(); // Clone, here, is a deep copy
    }

    /**
     * Creates a copy of this SVG selector.
     *
     * @return A copy of this SVG selector
     */
    @Override
    public SvgSelector copy() {
        return new SvgSelector(this);
    }

    /**
     * Gets the SVG value of the <code>SvgSelector</code>.
     *
     * @return An SVG document
     */
    public Document getValue() {
        return mySvgDocument;
    }

    /**
     * Sets the SVG value of the <code>SvgSelector</code>.
     *
     * @param anSvgDocument An SVG document
     * @return This selector
     */
    public SvgSelector setValue(final Document anSvgDocument) {
        mySvgDocument = anSvgDocument;
        return this;
    }

}
