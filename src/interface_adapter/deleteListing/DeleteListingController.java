package interface_adapter.deleteListing;

import use_case.deleteListing.DeleteListingInputBoundary;
import use_case.deleteListing.DeleteListingInputData;

public final class DeleteListingController {
    private final DeleteListingInputBoundary interactor;

    public DeleteListingController(DeleteListingInputBoundary interactor) {
        if (interactor == null) {
            throw new IllegalArgumentException("A delete-listing interactor is required.");
        }
        this.interactor = interactor;
    }

    public void execute(int listingId) {
        interactor.execute(new DeleteListingInputData(listingId));
    }
}
