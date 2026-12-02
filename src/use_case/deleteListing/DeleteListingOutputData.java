package use_case.deleteListing;

public final class DeleteListingOutputData {
    private final int listingId;

    public DeleteListingOutputData(int listingId) {
        this.listingId = listingId;
    }

    public int getListingId() {
        return listingId;
    }
}
