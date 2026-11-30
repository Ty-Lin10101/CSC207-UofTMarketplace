package interface_adapter.view_listing_details;

import use_case.view_listing_details.ViewListingDetailsInputBoundary;
import use_case.view_listing_details.ViewListingDetailsInputData;

public class ViewListingDetailsController {
    private final ViewListingDetailsInputBoundary interactor;

    public ViewListingDetailsController(ViewListingDetailsInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Opens a listing's item page.
     *
     * @param listingId the listing to open
     */
    public void execute(int listingId) {
        interactor.execute(new ViewListingDetailsInputData(listingId));
    }
}
