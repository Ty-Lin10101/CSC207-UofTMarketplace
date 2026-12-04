package interface_adapter.searchListings;

import use_case.searchListings.searchListingOutputBoundary;
import use_case.searchListings.searchListingOutputData;

public final class searchListingsPresenter implements searchListingOutputBoundary {
    private final searchListingsViewModel viewModel;

    public searchListingsPresenter(searchListingsViewModel viewModel) {
        if (viewModel == null) {
            throw new IllegalArgumentException("A search view model is required.");
        }
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(searchListingOutputData outputData) {
        viewModel.showResults(outputData.getListings());
    }
}
