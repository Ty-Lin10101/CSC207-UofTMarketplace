package interface_adapter.shared;

/**
 * The text a listing card shows, already formatted for display.
 *
 * @author Tony Lin
 */
public class ListingCardViewModel {
    private final int listingId;
    private final String title;
    private final String priceText;
    private final String category;
    private final String detailText;
    private final String imagePath;

    /**
     * Creates a card.
     *
     * @param listingId the listing ID
     * @param title the title
     * @param priceText the formatted price
     * @param category the category, used for the placeholder picture
     * @param detailText campus and condition, joined for display
     * @param imagePath the main photo, or null for a placeholder
     */
    public ListingCardViewModel(int listingId, String title, String priceText, String category,
                                String detailText, String imagePath) {
        this.listingId = listingId;
        this.title = title;
        this.priceText = priceText;
        this.category = category;
        this.detailText = detailText;
        this.imagePath = imagePath;
    }

    public int getListingId() {
        return listingId;
    }

    public String getTitle() {
        return title;
    }

    public String getPriceText() {
        return priceText;
    }

    public String getCategory() {
        return category;
    }

    public String getDetailText() {
        return detailText;
    }

    public String getImagePath() {
        return imagePath;
    }
}
