package use_case.view_listing_details;

public class ViewListingDetailsInputData {
    private final int listingId;

    public ViewListingDetailsInputData(int listingId) {
        this.listingId = listingId;
    }

    public int getListingId() {
        return listingId;
    }
}
