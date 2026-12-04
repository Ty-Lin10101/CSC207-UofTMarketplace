package interface_adapter.searchListings;

import Entities.Listing;
import use_case.searchListings.searchListingOutputBoundary;
import use_case.searchListings.searchListingOutputData;

import java.util.List;
import java.util.stream.Collectors;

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
        List<searchListingsViewModel.SearchResult> results = outputData.getListings().stream()
                .map(searchListingsPresenter::toSearchResult)
                .collect(Collectors.toList());
        viewModel.showResults(results);
    }

    private static searchListingsViewModel.SearchResult toSearchResult(Listing listing) {
        return new searchListingsViewModel.SearchResult(
                listing.getId(),
                listing.getName(),
                listing.getDescription(),
                listing.getPrice(),
                listing.getCategories(),
                listing.getCondition(),
                listing.getCampus(),
                listing.getTimePosted(),
                listing.getMainImage());
    }
}
