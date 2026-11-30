package interface_adapter.session;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Who is signed in, for the navigation bar.
 *
 * @author Tony Lin
 */
public class SessionViewModel {
    public static final String SESSION = "session";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private String username;
    private String displayName;

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isSignedIn() {
        return username != null;
    }

    /**
     * Records the signed-in user.
     *
     * @param newUsername the username
     * @param newDisplayName the name to show
     */
    public void signIn(String newUsername, String newDisplayName) {
        this.username = newUsername;
        this.displayName = newDisplayName;
        support.firePropertyChange(SESSION, null, this);
    }

    /** Clears the signed-in user. */
    public void signOut() {
        this.username = null;
        this.displayName = null;
        support.firePropertyChange(SESSION, null, this);
    }

    /**
     * Listens for sign-in changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
