package interface_adapter;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Which screen is showing. Presenters change it; the view manager listens and switches screens.
 *
 * @author Tony Lin
 */
public class ViewManagerModel {
    public static final String ACTIVE_VIEW = "activeView";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private String activeView = "";
    private String previousView = "";

    public String getActiveView() {
        return activeView;
    }

    /**
     * Returns the screen shown before the current one, for "Back" links.
     *
     * @return the previous screen's name, or an empty string
     */
    public String getPreviousView() {
        return previousView;
    }

    /**
     * Switches to another screen.
     *
     * @param viewName the name of the screen to show
     */
    public void setActiveView(String viewName) {
        final String previous = activeView;
        if (!previous.equals(viewName)) {
            previousView = previous;
        }
        activeView = viewName;
        support.firePropertyChange(ACTIVE_VIEW, previous, viewName);
    }

    /**
     * Listens for screen changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
