package interface_adapter.view_bookmarks;

import java.util.ArrayList;
import java.util.List;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.shared.DisplayFormat;
import interface_adapter.shared.ListingCardViewModel;
import use_case.view_bookmarks.BookmarkedListingData;
import use_case.view_bookmarks.ViewBookmarksOutputBoundary;
import use_case.view_bookmarks.ViewBookmarksOutputData;

public class ViewBookmarksPresenter implements ViewBookmarksOutputBoundary {
    public static final String EMPTY_MESSAGE = "You haven't saved any listings yet";

    private final ViewBookmarksViewModel viewModel;
    private final ViewManagerModel viewManagerModel;

    public ViewBookmarksPresenter(ViewBookmarksViewModel viewModel, ViewManagerModel viewManagerModel) {
        this.viewModel = viewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(ViewBookmarksOutputData outputData) {
        final List<ListingCardViewModel> cards = new ArrayList<>();
        for (BookmarkedListingData listing : outputData.getBookmarks()) {
            cards.add(new ListingCardViewModel(listing.getListingId(), listing.getName(),
                    DisplayFormat.price(listing.getPrice()), listing.getCategory(),
                    DisplayFormat.joinDetails(listing.getCampus(), listing.getCondition()),
                    listing.getMainImage()));
        }
        viewModel.setBookmarks(cards);
        if (cards.isEmpty()) {
            viewModel.setMessage(EMPTY_MESSAGE);
        }
        else {
            viewModel.setMessage("");
        }
        viewModel.notifyViewOfChange();
        viewManagerModel.setActiveView(ViewNames.BOOKMARKS);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setBookmarks(new ArrayList<>());
        viewModel.setMessage(errorMessage);
        viewModel.notifyViewOfChange();
        viewManagerModel.setActiveView(ViewNames.BOOKMARKS);
    }
}
