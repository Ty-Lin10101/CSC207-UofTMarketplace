package interface_adapter.create_listing;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

import use_case.create_listing.CreateListingInputBoundary;

/**
 * The Sell form's results. An {@link #ERROR} event carries the message; a
 * {@link #PUBLISHED_LISTING} event carries the new listing's ID.
 */
public final class CreateListingViewModel {
    public static final String ERROR = "error";
    public static final String PUBLISHED_LISTING = "publishedListing";
    public static final int MAX_PHOTOS = CreateListingInputBoundary.MAX_PHOTOS;

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

    /**
     * Listens for results.
     *
     * @param listener the listener
     */
    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    void showError(String message) {
        changes.firePropertyChange(ERROR, null, message);
    }

    void showPublishedListing(int listingId) {
        changes.firePropertyChange(PUBLISHED_LISTING, null, listingId);
    }
}
