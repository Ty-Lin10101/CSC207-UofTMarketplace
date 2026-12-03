package interface_adapter.view_profile;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * View model for the profile screen.
 *
 * @author Tony Lin
 */
public class ProfileViewModel {
    public static final String VIEW_NAME = "profile";
    /** Fired when a profile should be drawn again. */
    public static final String STATE = "state";
    /** Fired for errors only, so the screen keeps what the user typed. */
    public static final String ERROR = "error";

    private ProfileState state = new ProfileState();
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    public ProfileState getState() {
        return state;
    }

    public void setState(ProfileState state) {
        this.state = state;
    }

    /** Tells the screen to show the current state. */
    public void firePropertyChanged() {
        support.firePropertyChange(STATE, null, state);
    }

    /** Tells the screen to show the current message without redrawing the form. */
    public void fireError() {
        support.firePropertyChange(ERROR, null, state.getMessage());
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
