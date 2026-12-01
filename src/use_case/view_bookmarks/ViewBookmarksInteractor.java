package use_case.view_bookmarks;

import java.io.IOException;
import use_case.bookmark_listing.BookmarkRepository;

public class ViewBookmarksInteractor implements ViewBookmarksInputBoundary {
    private final BookmarkRepository dataAccess;
    private final ViewBookmarksOutputBoundary presenter;

    public ViewBookmarksInteractor(BookmarkRepository dataAccess,
                                   ViewBookmarksOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        if (!dataAccess.isSignedIn()) {
            presenter.prepareFailView("Log in to view your bookmarks.");
            return;
        }
        try {
            presenter.prepareSuccessView(new ViewBookmarksOutputData(dataAccess.getBookmarks()));
        } catch (IOException exception) {
            presenter.prepareFailView("Couldn't load your bookmarks. Please try again.");
        }
    }
}
