package interface_adapter.searchListings;

import use_case.searchListings.searchListingInputBoundary;
import use_case.searchListings.searchListingInputData;
import use_case.searchListings.SearchListingFilters;

public final class searchListingsController {
    private final searchListingInputBoundary searchListingsInteractor;

    public searchListingsController(searchListingInputBoundary searchListingsInteractor) {
        this.searchListingsInteractor = searchListingsInteractor;
    }

    public void execute(String userInput) {
        execute(userInput, SearchListingFilters.none());
    }

    public void execute(String userInput, SearchListingFilters filters) {
        searchListingInputData inputData = new searchListingInputData(userInput, filters);
        searchListingsInteractor.execute(inputData);
    }
}