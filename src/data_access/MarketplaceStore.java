package data_access;

import use_case.bookmark_listing.BookmarkListingDataAccessInterface;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.login.LoginUserDataAccessInterface;
import use_case.logout.LogoutDataAccessInterface;
import use_case.search_listings.SearchListingsDataAccessInterface;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.view_listing_details.ViewListingDetailsDataAccessInterface;

/**
 * Everything the app stores, in one place. Both the offline in-memory store and the
 * Supabase store implement it, so the app can use either without other changes.
 */
public interface MarketplaceStore extends
        SignupUserDataAccessInterface,
        LoginUserDataAccessInterface,
        LogoutDataAccessInterface,
        CreateListingDataAccessInterface,
        SearchListingsDataAccessInterface,
        ViewListingDetailsDataAccessInterface,
        BookmarkListingDataAccessInterface,
        MarketplaceAccounts {
}
