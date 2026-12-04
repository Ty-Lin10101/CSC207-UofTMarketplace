package interface_adapter.searchListings;

import use_case.searchListings.searchListingInputBoundary;
import use_case.searchListings.searchListingInputData;
import use_case.searchListings.SearchListingFilters;

public final class searchListingsController {
    private final searchListingInputBoundary searchListingsInteractor;

    public searchListingsController(searchListingInputBoundary searchListingsInteractor) {
        this.searchListingsInteractor = searchListingsInteractor;
    }

    public void execute(String userInput, Double minimumPrice, Double maximumPrice,
                        String category, String condition, String campus) {
        SearchListingFilters filters = new SearchListingFilters(
                minimumPrice, maximumPrice, category, condition, campus);
        searchListingInputData inputData = new searchListingInputData(userInput, filters);
        searchListingsInteractor.execute(inputData);
    }
}