package interface_adapter.view_listing_details;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What the item page shows, already formatted. */
public class ViewListingDetailsViewModel {
    public static final String LISTING = "listing";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private int listingId;
    private String title = "";
    private String description = "";
    private String priceText = "";
    private String condition = "";
    private String category = "";
    private String campus = "";
    private String statusText = "";
    private String postedText = "";
    private String sellerName = "";
    private String sellerUsername;
    private String sellerRatingText = "";
    private List<String> imagePaths = new ArrayList<>();
    private boolean bookmarked;
    private String errorMessage;

    /**
     * Shows a listing.
     *
     * @param details the formatted details
     */
    public void showListing(Details details) {
        this.listingId = details.listingId;
        this.title = details.title;
        this.description = details.description;
        this.priceText = details.priceText;
        this.condition = details.condition;
        this.category = details.category;
        this.campus = details.campus;
        this.statusText = details.statusText;
        this.postedText = details.postedText;
        this.sellerName = details.sellerName;
        this.sellerUsername = details.sellerUsername;
        this.sellerRatingText = details.sellerRatingText;
        this.imagePaths = new ArrayList<>(details.imagePaths);
        this.bookmarked = details.bookmarked;
        this.errorMessage = null;
        support.firePropertyChange(LISTING, null, this);
    }

    /**
     * Shows that the listing can't be displayed.
     *
     * @param message the reason
     */
    public void showError(String message) {
        this.listingId = 0;
        this.errorMessage = message;
        support.firePropertyChange(LISTING, null, this);
    }

    /**
     * Updates the bookmark state after the buyer saves or unsaves this listing.
     *
     * @param isBookmarked whether it is now saved
     */
    public void setBookmarked(boolean isBookmarked) {
        this.bookmarked = isBookmarked;
        support.firePropertyChange(LISTING, null, this);
    }

    /**
     * Listens for changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public int getListingId() {
        return listingId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getPriceText() {
        return priceText;
    }

    public String getCondition() {
        return condition;
    }

    public String getCategory() {
        return category;
    }

    public String getCampus() {
        return campus;
    }

    public String getStatusText() {
        return statusText;
    }

    public String getPostedText() {
        return postedText;
    }

    public String getSellerName() {
        return sellerName;
    }

    public String getSellerUsername() {
        return sellerUsername;
    }

    public String getSellerRatingText() {
        return sellerRatingText;
    }

    public List<String> getImagePaths() {
        return Collections.unmodifiableList(imagePaths);
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /** The formatted fields of one listing, grouped so the presenter can set them at once. */
    public static final class Details {
        private int listingId;
        private String title;
        private String description;
        private String priceText;
        private String condition;
        private String category;
        private String campus;
        private String statusText;
        private String postedText;
        private String sellerName;
        private String sellerUsername;
        private String sellerRatingText;
        private List<String> imagePaths = new ArrayList<>();
        private boolean bookmarked;

        /**
         * Sets the listing's identity and text.
         *
         * @param id the listing ID
         * @param newTitle the title
         * @param newDescription the description
         * @param newPriceText the formatted price
         * @return these details
         */
        public Details listing(int id, String newTitle, String newDescription, String newPriceText) {
            this.listingId = id;
            this.title = newTitle;
            this.description = newDescription;
            this.priceText = newPriceText;
            return this;
        }

        /**
         * Sets the facts shown under the price.
         *
         * @param newCondition the condition
         * @param newCategory the category
         * @param newCampus the campus
         * @param newStatus the status label
         * @param newPosted when it was posted
         * @return these details
         */
        public Details facts(String newCondition, String newCategory, String newCampus, String newStatus,
                             String newPosted) {
            this.condition = newCondition;
            this.category = newCategory;
            this.campus = newCampus;
            this.statusText = newStatus;
            this.postedText = newPosted;
            return this;
        }

        /**
         * Sets the seller.
         *
         * @param name the seller's name
         * @param username the seller's username, or null if unknown
         * @param ratingText the formatted rating
         * @return these details
         */
        public Details seller(String name, String username, String ratingText) {
            this.sellerName = name;
            this.sellerUsername = username;
            this.sellerRatingText = ratingText;
            return this;
        }

        /**
         * Sets the photos and bookmark state.
         *
         * @param paths photo locations, main photo first
         * @param isBookmarked whether the buyer saved it
         * @return these details
         */
        public Details media(List<String> paths, boolean isBookmarked) {
            this.imagePaths = new ArrayList<>(paths);
            this.bookmarked = isBookmarked;
            return this;
        }
    }
}
