package use_case.view_listing_details;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything the item page shows. Contains only plain values, no entities. */
public class ViewListingDetailsOutputData {
    private final int id;
    private final String title;
    private final String description;
    private final double price;
    private final String condition;
    private final List<String> categories;
    private final String campus;
    private final String status;
    private final LocalDateTime timePosted;
    private final SellerData seller;
    private final List<String> imageGallery;
    private final boolean bookmarked;

    /**
     * Creates the item page data.
     *
     * @param listing the listing's own fields
     * @param seller who is selling it
     * @param bookmarked whether the signed-in user saved it
     */
    public ViewListingDetailsOutputData(ListingFields listing, SellerData seller, boolean bookmarked) {
        this.id = listing.id;
        this.title = listing.title;
        this.description = listing.description;
        this.price = listing.price;
        this.condition = listing.condition;
        this.categories = Collections.unmodifiableList(new ArrayList<>(listing.categories));
        this.campus = listing.campus;
        this.status = listing.status;
        this.timePosted = listing.timePosted;
        this.imageGallery = Collections.unmodifiableList(new ArrayList<>(listing.imageGallery));
        this.seller = seller;
        this.bookmarked = bookmarked;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public String getCondition() {
        return condition;
    }

    public List<String> getCategories() {
        return categories;
    }

    public String getCampus() {
        return campus;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getTimePosted() {
        return timePosted;
    }

    public String getSellerName() {
        return seller.name;
    }

    public String getSellerUsername() {
        return seller.username;
    }

    public float getSellerRating() {
        return seller.rating;
    }

    public int getSellerReviewCount() {
        return seller.reviewCount;
    }

    public List<String> getImageGallery() {
        return imageGallery;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    /** The listing's own fields, grouped to keep the constructor short. */
    public static final class ListingFields {
        private final int id;
        private final String title;
        private final String description;
        private final double price;
        private final String condition;
        private final List<String> categories;
        private final String campus;
        private final String status;
        private final LocalDateTime timePosted;
        private final List<String> imageGallery;

        /**
         * Groups the listing's fields.
         *
         * @param id the ID
         * @param title the title
         * @param description the description
         * @param price the price
         * @param condition the condition
         * @param categories the categories
         * @param campus the campus
         * @param status the status name
         * @param timePosted when it was posted
         * @param imageGallery photo locations, main photo first
         */
        public ListingFields(int id, String title, String description, double price, String condition,
                             List<String> categories, String campus, String status,
                             LocalDateTime timePosted, List<String> imageGallery) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.price = price;
            this.condition = condition;
            this.categories = categories;
            this.campus = campus;
            this.status = status;
            this.timePosted = timePosted;
            this.imageGallery = imageGallery;
        }
    }

    /** Public information about the seller. */
    public static final class SellerData {
        private final String name;
        private final String username;
        private final float rating;
        private final int reviewCount;

        /**
         * Creates seller data.
         *
         * @param name display name
         * @param username username, or null if the seller is unknown
         * @param rating average star rating
         * @param reviewCount number of reviews
         */
        public SellerData(String name, String username, float rating, int reviewCount) {
            this.name = name;
            this.username = username;
            this.rating = rating;
            this.reviewCount = reviewCount;
        }
    }
}
