package use_case.view_listing_details;

public interface ViewListingDetailsOutputBoundary {
    /**
     * Shows the listing.
     *
     * @param outputData the listing details
     */
    void prepareSuccessView(ViewListingDetailsOutputData outputData);

    /**
     * Shows why the listing can't be displayed.
     *
     * @param errorMessage the message for the buyer
     */
    void prepareFailView(String errorMessage);
}
