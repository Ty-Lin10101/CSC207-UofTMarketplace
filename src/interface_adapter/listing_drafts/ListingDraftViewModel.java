package interface_adapter.listing_drafts;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import use_case.listing_drafts.ListingDraft;

/** State for the seller's drafts, independent of the create-listing screen. */
public final class ListingDraftViewModel {
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private List<ListingDraft> drafts = List.of();
    private String message = "";

    public List<ListingDraft> getDrafts() {
        return drafts;
    }

    public String getMessage() {
        return message;
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    void show(List<ListingDraft> saved, String notice) {
        drafts = List.copyOf(saved);
        message = notice;
        support.firePropertyChange("drafts", null, this);
    }
}
