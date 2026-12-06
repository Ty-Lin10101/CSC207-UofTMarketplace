package use_case.ViewListingDetails;

public class ViewListingDetailsInputData {
    private final int listingId;


    public ViewListingDetailsInputData(int listingID) {
        listingId = listingID;
    }

    public int getListingID() {
        return listingId;
    }
}
