package use_case.view_listing_details;

public interface ViewListingDetailsInputBoundary {
    /**
     * Loads one listing and sends it to the presenter.
     *
     * @param inputData which listing to show
     */
    void execute(ViewListingDetailsInputData inputData);
}
