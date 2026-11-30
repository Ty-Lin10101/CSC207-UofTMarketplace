package use_case.search_listings;

import java.util.List;

import entity.Listing;

public interface SearchListingsDataAccessInterface {
    /**
     * Finds listings whose title, description or category contains the keyword,
     * ignoring case. A blank keyword returns every listing.
     *
     * @param keyword one search word
     * @return the matching listings
     */
    List<Listing> findListingsByKeyword(String keyword);
}
