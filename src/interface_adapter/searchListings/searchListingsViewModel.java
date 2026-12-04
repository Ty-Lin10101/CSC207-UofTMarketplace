package interface_adapter.searchListings;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class searchListingsViewModel {
    public static final String RESULTS = "results";

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    void showResults(List<SearchResult> listings) {
        changes.firePropertyChange(RESULTS, null, new SearchResults(listings));
    }

    public static final class SearchResults {
        private final List<SearchResult> listings;

        private SearchResults(List<SearchResult> listings) {
            this.listings = List.copyOf(listings);
        }

        public List<SearchResult> getListings() {
            return listings;
        }
    }

    public static final class SearchResult {
        private final int id;
        private final String name;
        private final String description;
        private final double price;
        private final List<String> categories;
        private final String condition;
        private final String campus;
        private final LocalDateTime timePosted;
        private final String mainImage;

        SearchResult(int id, String name, String description, double price, List<String> categories,
                     String condition, String campus, LocalDateTime timePosted, String mainImage) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.price = price;
            this.categories = categories == null
                    ? List.of()
                    : Collections.unmodifiableList(new ArrayList<>(categories));
            this.condition = condition;
            this.campus = campus;
            this.timePosted = timePosted;
            this.mainImage = mainImage;
        }

        public int getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public double getPrice() {
            return price;
        }

        public List<String> getCategories() {
            return categories;
        }

        public String getCondition() {
            return condition;
        }

        public String getCampus() {
            return campus;
        }

        public LocalDateTime getTimePosted() {
            return timePosted;
        }

        public String getMainImage() {
            return mainImage;
        }
    }
}
