package use_case.bookmark_listing;

import entity.Listing;
import entity.User;
import use_case.DataAccessException;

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
        try {
            run(inputData);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(DataAccessException.USER_MESSAGE);
        }
    }

    private void run(BookmarkListingInputData inputData) {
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
