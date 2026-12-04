package use_case.deleteListing;

public final class DeleteListingInputData {
    private final int listingId;

    public DeleteListingInputData(int listingId) {
        this.listingId = listingId;
    }

    public int getListingId() {
        return listingId;
    }
}
