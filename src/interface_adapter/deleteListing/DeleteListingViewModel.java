package interface_adapter.deleteListing;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public final class DeleteListingViewModel {
    public static final String STATE = "deleteListing";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private boolean deleted;
    private int deletedListingId;
    private String errorMessage;

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    void showDeleted(int listingId) {
        deleted = true;
        deletedListingId = listingId;
        errorMessage = null;
        changes.firePropertyChange(STATE, null, this);
    }

    void showError(String message) {
        deleted = false;
        errorMessage = message;
        changes.firePropertyChange(STATE, null, this);
    }

    public boolean isDeleted() {
        return deleted;
    }

    public int getDeletedListingId() {
        return deletedListingId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
