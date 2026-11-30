package use_case.bookmark_listing;

import entity.Listing;
import entity.User;

public interface BookmarkListingDataAccessInterface {
    String getCurrentUsername();
    User getUser(String username);
    Listing getListing(int listingId);

    void saveUser(User user);
}
