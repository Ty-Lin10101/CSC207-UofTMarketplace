package use_case.bookmark_listing;

import entity.Listing;
import entity.User;

public class BookmarkListingInteractor implements BookmarkListingInputBoundary {
    private final BookmarkListingDataAccessInterface dataAccess;
    private final BookmarkListingOutputBoundary presenter;

    public BookmarkListingInteractor(BookmarkListingDataAccessInterface dataAccess,
                                     BookmarkListingOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(BookmarkListingInputData inputData) {
        final String username = dataAccess.getCurrentUsername();
        User user = null;
        if (username != null) {
            user = dataAccess.getUser(username);
        }
        if (user == null) {
            presenter.prepareFailView("Log in to bookmark a listing.");
            return;
        }

        final int listingId = inputData.getListingId();
        final Listing listing = dataAccess.getListing(listingId);
        if (listing == null) {
            presenter.prepareFailView("This listing is no longer available.");
            return;
        }

        final boolean bookmarked = !user.hasBookmark(listing);
        if (bookmarked) {
            user.addBookmark(listing);
        }
        else {
            user.removeBookmark(listing);
        }

        dataAccess.saveUser(user);
        presenter.prepareSuccessView(new BookmarkListingOutputData(listingId, bookmarked));
    }
}
