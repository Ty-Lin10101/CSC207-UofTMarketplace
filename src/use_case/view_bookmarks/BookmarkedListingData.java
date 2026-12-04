package use_case.view_bookmarks;

public class BookmarkedListingData {
    private final int listingId;
    private final String name;
    private final double price;
    private final String mainImage;

    public BookmarkedListingData(int listingId, String name, double price) {
        this(listingId, name, price, null);
    }

    public BookmarkedListingData(int listingId, String name, double price, String mainImage) {
        this.listingId = listingId;
        this.name = name;
        this.price = price;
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

    public String getMainImage() {
        return mainImage;
    }
}