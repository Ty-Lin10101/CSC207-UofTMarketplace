package data_access;

import Entities.Listing;
import Entities.User;
import java.util.ArrayList;
import java.util.List;
import use_case.bookmark_listing.BookmarkListingDataAccessInterface;
import use_case.view_bookmarks.BookmarkedListingData;

/** Adapts the demo's existing users and listings to the two bookmark use cases. */
public abstract class UserBookmarkRepository implements BookmarkListingDataAccessInterface {
    private User currentUser() {
        return getUser(getCurrentUsername());
    }

    @Override
    public boolean isSignedIn() {
        return currentUser() != null;
    }

    @Override
    public Boolean toggleBookmark(int listingId) {
        User user = currentUser();
        Listing listing = getListing(listingId);
        if (listing == null) {
            return null;
        }
        for (int i = 0; i < user.getBookmarks().size(); i++) {
            Listing saved = user.getBookmarks().get(i);
            if (saved.getId() == listingId) {
                user.removeBookmark(saved);
                saveUser(user);
                return false;
            }
        }
        user.addBookmark(listing);
        saveUser(user);
        return true;
    }

    @Override
    public List<BookmarkedListingData> getBookmarks() {
        User user = currentUser();
        List<BookmarkedListingData> rows = new ArrayList<>();
        List<Listing> deleted = new ArrayList<>();
        for (Listing saved : user.getBookmarks()) {
            Listing listing = getListing(saved.getId());
            if (listing == null) {
                deleted.add(saved);
            } else {
                rows.add(new BookmarkedListingData(listing.getId(), listing.getName(), listing.getPrice(),
                        listing.getMainImage()));
            }
        }
        if (!deleted.isEmpty()) {
            for (Listing listing : deleted) {
                user.removeBookmark(listing);
            }
            saveUser(user);
        }
        return rows;
    }
}
