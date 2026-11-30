package use_case.search_listings;

import java.time.LocalDateTime;

/** What a search result card shows about one listing. Contains no entity references. */
public class ListingSummaryData {
    private final int listingId;
    private final String title;
    private final double price;
    private final String category;
    private final String condition;
    private final String campus;
    private final String mainImage;
    private final LocalDateTime timePosted;

    /**
     * Creates a summary.
     *
     * @param listingId the listing ID
     * @param title the title
     * @param price the price in dollars
     * @param category the main category
     * @param condition the item condition
     * @param campus the campus
     * @param mainImage the main photo location, or null
     * @param timePosted when it was posted
     */
    public ListingSummaryData(int listingId, String title, double price, String category,
                              String condition, String campus, String mainImage,
                              LocalDateTime timePosted) {
        this.listingId = listingId;
        this.title = title;
        this.price = price;
        this.category = category;
        this.condition = condition;
        this.campus = campus;
        this.mainImage = mainImage;
        this.timePosted = timePosted;
    }

    public int getListingId() {
        return listingId;
    }

    public String getTitle() {
        return title;
    }

    public double getPrice() {
        return price;
    }

    public String getCategory() {
        return category;
    }

    public String getCondition() {
        return condition;
    }

    public String getCampus() {
        return campus;
    }

    public String getMainImage() {
        return mainImage;
    }

    public LocalDateTime getTimePosted() {
        return timePosted;
    }
}
