package interface_adapter.search_listings;

import java.util.ArrayList;
import java.util.List;

import interface_adapter.shared.DisplayFormat;
import interface_adapter.shared.ListingCardViewModel;
import use_case.search_listings.ListingSummaryData;
import use_case.search_listings.SearchListingsOutputBoundary;
import use_case.search_listings.SearchListingsOutputData;

/**
 * Turns search results into listing cards.
 *
 * @author Tony Lin
 */
public class SearchListingsPresenter implements SearchListingsOutputBoundary {
    private final SearchListingsViewModel viewModel;

    public SearchListingsPresenter(SearchListingsViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(SearchListingsOutputData outputData) {
        final List<ListingCardViewModel> cards = new ArrayList<>();
        for (ListingSummaryData listing : outputData.getListings()) {
            cards.add(new ListingCardViewModel(listing.getListingId(), listing.getTitle(),
                    DisplayFormat.price(listing.getPrice()), listing.getCategory(),
                    DisplayFormat.joinDetails(listing.getCampus(), listing.getCondition()),
                    listing.getMainImage()));
        }
        final String heading;
        if (outputData.getKeywords().isEmpty()) {
            heading = "All listings";
        }
        else {
            heading = "Results for \u201c" + outputData.getKeywords() + "\u201d";
        }
        final String count;
        if (cards.size() == 1) {
            count = "1 item";
        }
        else {
            count = cards.size() + " items";
        }
        viewModel.showResults(cards, heading, count);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.showError(errorMessage);
    }
}
