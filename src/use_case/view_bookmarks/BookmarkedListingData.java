package use_case.view_bookmarks;

/** One saved listing, as the bookmarks page shows it. */
public class BookmarkedListingData {
    private final int listingId;
    private final String name;
    private final double price;
    private final String category;
    private final String condition;
    private final String campus;
    private final String mainImage;

    /**
     * Creates a saved listing summary.
     *
     * @param listingId the listing ID
     * @param name the title
     * @param price the price
     * @param category the main category
     * @param condition the condition
     * @param campus the campus
     * @param mainImage the main photo, or null
     */
    public BookmarkedListingData(int listingId, String name, double price, String category,
                                 String condition, String campus, String mainImage) {
        this.listingId = listingId;
        this.name = name;
        this.price = price;
        this.category = category;
        this.condition = condition;
        this.campus = campus;
        this.mainImage = mainImage;
    }

    public int getListingId() {
        return listingId;
    }

    public String getName() {
        return name;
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
}
