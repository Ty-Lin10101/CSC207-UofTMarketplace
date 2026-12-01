package data_access.deleteListing;

import data_access.InMemoryMarketplaceDataAccessObject;

import java.io.IOException;

import use_case.deleteListing.DeleteListingDataAccessInterface;

public final class InMemoryDeleteListingDataAccessObject implements DeleteListingDataAccessInterface {
    private final InMemoryMarketplaceDataAccessObject marketplace;

    public InMemoryDeleteListingDataAccessObject(InMemoryMarketplaceDataAccessObject marketplace) {
        if (marketplace == null) {
            throw new IllegalArgumentException("The marketplace store is required.");
        }
        this.marketplace = marketplace;
    }

    @Override
    public boolean deleteListing(int listingId) throws IOException {
        return marketplace.deleteListingForCurrentUser(listingId);
    }
}
