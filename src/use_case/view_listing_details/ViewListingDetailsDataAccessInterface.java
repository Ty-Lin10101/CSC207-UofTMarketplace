package use_case.view_listing_details;

import entity.Listing;

public interface ViewListingDetailsDataAccessInterface {
    /**
     * Finds a listing.
     *
     * @param listingId the listing ID
     * @return the listing, or null if it doesn't exist
     */
    Listing getListingById(int listingId);

    /**
     * Returns whether the signed-in user has bookmarked the listing.
     *
     * @param listingId the listing ID
     * @return false when nobody is signed in
     */
    boolean isBookmarkedByCurrentUser(int listingId);
}
