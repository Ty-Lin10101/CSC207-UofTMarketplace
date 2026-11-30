package interface_adapter.signup;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class SignupViewModel {
    public static final String STATE = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private SignupState state = new SignupState();

    public SignupState getState() {
        return state;
    }

    public void setState(SignupState newState) {
        this.state = newState;
    }

    /** Tells the view the state changed. */
    public void firePropertyChanged() {
        support.firePropertyChange(STATE, null, this.state);
    }

    /**
     * Listens for state changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
