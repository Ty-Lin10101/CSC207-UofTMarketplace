package use_case.bookmark_listing;

import java.io.IOException;
import java.util.List;
import use_case.view_bookmarks.BookmarkedListingData;

/** Bookmark operations for the current signed-in account. */
public interface BookmarkRepository {
    boolean isSignedIn();

    /** Returns null if the listing has been removed, otherwise the new bookmark state. */
    Boolean toggleBookmark(int listingId) throws IOException;

    List<BookmarkedListingData> getBookmarks() throws IOException;
}
