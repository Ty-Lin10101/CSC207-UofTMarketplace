package interface_adapter.view_bookmarks;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import interface_adapter.shared.ListingCardViewModel;

public class ViewBookmarksViewModel {
    public static final String BOOKMARKS = "bookmarks";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private List<ListingCardViewModel> bookmarks = new ArrayList<>();
    private String message = "";

    public List<ListingCardViewModel> getBookmarks() {
        return Collections.unmodifiableList(bookmarks);
    }

    /**
     * Replaces the saved listings shown.
     *
     * @param cards the saved listings
     */
    public void setBookmarks(List<ListingCardViewModel> cards) {
        this.bookmarks = new ArrayList<>(cards);
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String newMessage) {
        this.message = newMessage;
    }

    /**
     * Listens for changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /** Tells the view to redraw. */
    public void notifyViewOfChange() {
        support.firePropertyChange(BOOKMARKS, null, this);
    }
}
