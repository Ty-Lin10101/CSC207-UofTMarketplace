package interface_adapter.searchListings;

import Entities.Listing;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

public class searchListingsViewModel {
    public static final String RESULTS = "results";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    void showResults(List<Listing> listings) {
        changes.firePropertyChange(RESULTS, null, new SearchResults(listings));
    }

    public static final class SearchResults {
        private final List<Listing> listings;

        private SearchResults(List<Listing> listings) {
            this.listings = List.copyOf(listings);
        }

        public List<Listing> getListings() {
            return listings;
        }
    }
}
