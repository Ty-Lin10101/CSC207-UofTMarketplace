package interface_adapter.bookmark_listing;

import interface_adapter.view_listing_details.ViewListingDetailsViewModel;
import use_case.bookmark_listing.BookmarkListingOutputBoundary;
import use_case.bookmark_listing.BookmarkListingOutputData;

public class BookmarkListingPresenter implements BookmarkListingOutputBoundary {
    private final BookmarkListingViewModel viewModel;
    private final ViewListingDetailsViewModel detailsViewModel;

    /**
     * Creates the presenter.
     *
     * @param viewModel bookmark status and errors
     * @param detailsViewModel the item page, whose Save button reflects the new state
     */
    public BookmarkListingPresenter(BookmarkListingViewModel viewModel,
                                    ViewListingDetailsViewModel detailsViewModel) {
        this.viewModel = viewModel;
        this.detailsViewModel = detailsViewModel;
    }

    @Override
    public void prepareSuccessView(BookmarkListingOutputData outputData) {
        viewModel.setBookmarked(outputData.isBookmarked());
        viewModel.setErrorMessage(null);
        viewModel.notifyViewOfChange();
        if (detailsViewModel.getListingId() == outputData.getListingId()) {
            detailsViewModel.setBookmarked(outputData.isBookmarked());
        }
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setErrorMessage(errorMessage);
        viewModel.notifyViewOfChange();
    }
}
