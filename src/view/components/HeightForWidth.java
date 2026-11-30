package view.components;

/**
 * A component whose height depends on how wide it is, such as a card with a fixed-ratio photo.
 *
 * @author Tony Lin
 */
public interface HeightForWidth {
    /**
     * Returns the height this component needs at a given width.
     *
     * @param width the width it will get
     * @return the height it needs
     */
    int heightForWidth(int width);
}
