package use_case.bookmark_listing;

import java.io.IOException;

public class BookmarkListingInteractor implements BookmarkListingInputBoundary {
    private final BookmarkRepository dataAccess;
    private final BookmarkListingOutputBoundary presenter;

    public BookmarkListingInteractor(BookmarkRepository dataAccess, BookmarkListingOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(BookmarkListingInputData inputData) {
        if (!dataAccess.isSignedIn()) {
            presenter.prepareFailView("Log in to bookmark a listing.");
            return;
        }
        int id = inputData.getListingId();
        try {
            Boolean bookmarked = dataAccess.toggleBookmark(id);
            if (bookmarked == null) {
                presenter.prepareFailView("This listing is no longer available");
            } else {
                presenter.prepareSuccessView(new BookmarkListingOutputData(id, bookmarked));
            }
        } catch (IOException exception) {
            presenter.prepareFailView("Couldn't update your bookmarks. Refresh your bookmarks and try again.");
        }
    }
}
