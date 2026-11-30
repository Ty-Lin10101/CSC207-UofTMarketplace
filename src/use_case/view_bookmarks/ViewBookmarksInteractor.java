package use_case.view_bookmarks;

import java.util.ArrayList;
import java.util.List;

import entity.Listing;
import entity.User;
import use_case.DataAccessException;
import use_case.bookmark_listing.BookmarkListingDataAccessInterface;

public class ViewBookmarksInteractor implements ViewBookmarksInputBoundary {
    private final BookmarkListingDataAccessInterface dataAccess;
    private final ViewBookmarksOutputBoundary presenter;

    public ViewBookmarksInteractor(BookmarkListingDataAccessInterface dataAccess,
                                   ViewBookmarksOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        try {
            run();
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(DataAccessException.USER_MESSAGE);
        }
    }

    private void run() {
        final String username = dataAccess.getCurrentUsername();
        User user = null;
        if (username != null) {
            user = dataAccess.getUser(username);
        }

        if (user == null) {
            presenter.prepareFailView("Log in to view your bookmarks.");
            return;
        }

        final List<BookmarkedListingData> rows = new ArrayList<>();
        final List<Listing> deletedBookmarks = new ArrayList<>();
        for (Listing savedListing : user.getBookmarks()) {
            final Listing listing = dataAccess.getListing(savedListing.getId());
            if (listing == null) {
                deletedBookmarks.add(savedListing);
            }
            else {
                rows.add(toRow(listing));
            }
        }

        // Quietly drop bookmarks for listings that were deleted since they were saved.
        if (!deletedBookmarks.isEmpty()) {
            for (Listing deletedListing : deletedBookmarks) {
                user.removeBookmark(deletedListing);
            }
            dataAccess.saveUser(user);
        }
        presenter.prepareSuccessView(new ViewBookmarksOutputData(rows));
    }

    private static BookmarkedListingData toRow(Listing listing) {
        String category = "";
        if (!listing.getCategories().isEmpty()) {
            category = listing.getCategories().get(0);
        }
        return new BookmarkedListingData(listing.getId(), listing.getName(), listing.getPrice(), category,
                listing.getCondition(), listing.getCampus(), listing.getMainImage());
    }
}
