package interface_adapter.search_listings;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import interface_adapter.shared.ListingCardViewModel;

/**
 * What the Browse screen shows: result cards, heading and errors.
 *
 * @author Tony Lin
 */
public class SearchListingsViewModel {
    public static final String RESULTS = "results";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private List<ListingCardViewModel> cards = new ArrayList<>();
    private String heading = "All listings";
    private String countText = "";
    private String errorMessage;

    public List<ListingCardViewModel> getCards() {
        return Collections.unmodifiableList(cards);
    }

    public String getHeading() {
        return heading;
    }

    public String getCountText() {
        return countText;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Replaces the results shown.
     *
     * @param newCards the result cards
     * @param newHeading the heading above them
     * @param newCountText how many there are
     */
    public void showResults(List<ListingCardViewModel> newCards, String newHeading, String newCountText) {
        this.cards = new ArrayList<>(newCards);
        this.heading = newHeading;
        this.countText = newCountText;
        this.errorMessage = null;
        support.firePropertyChange(RESULTS, null, this);
    }

    /**
     * Shows why the search couldn't run, keeping the previous results.
     *
     * @param message the message
     */
    public void showError(String message) {
        this.errorMessage = message;
        support.firePropertyChange(RESULTS, null, this);
    }

    /**
     * Listens for new results.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
