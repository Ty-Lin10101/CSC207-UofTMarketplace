package app;

import Entities.User;
import data_access.InMemoryMarketplaceDataAccessObject;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.searchListings.searchListingDataAccessInterface;

/**
 * Collects the independently selectable data-access implementations for the app's use cases.
 */
public final class MarketplaceDataAccessConfiguration {
    private final CreateListingDataAccessInterface createListingDataAccess;
    private final searchListingDataAccessInterface searchListingDataAccess;

    private MarketplaceDataAccessConfiguration(
            CreateListingDataAccessInterface createListingDataAccess,
            searchListingDataAccessInterface searchListingDataAccess) {
        if (createListingDataAccess == null || searchListingDataAccess == null) {
            throw new IllegalArgumentException("Data access is required for both listing use cases.");
        }
        this.createListingDataAccess = createListingDataAccess;
        this.searchListingDataAccess = searchListingDataAccess;
    }

    /**
     * Uses one in-memory store for both use cases so newly created listings are searchable.
     */
    public static MarketplaceDataAccessConfiguration inMemory(User seller) {
        InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject(seller);
        return new MarketplaceDataAccessConfiguration(store, store);
    }

    /**
     * Allows each use case to use its own implementation, such as separate in-memory or Supabase DAOs.
     */
    public static MarketplaceDataAccessConfiguration using(
            CreateListingDataAccessInterface createListingDataAccess,
            searchListingDataAccessInterface searchListingDataAccess) {
        return new MarketplaceDataAccessConfiguration(createListingDataAccess, searchListingDataAccess);
    }

    public CreateListingDataAccessInterface createListingDataAccess() {
        return createListingDataAccess;
    }

    public searchListingDataAccessInterface searchListingDataAccess() {
        return searchListingDataAccess;
    }
}
