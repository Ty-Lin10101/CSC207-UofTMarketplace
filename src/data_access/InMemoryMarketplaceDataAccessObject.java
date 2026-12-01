package data_access;

import Entities.Listing;
import Entities.User;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.searchListings.searchListingDataAccessInterface;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class InMemoryMarketplaceDataAccessObject implements
        CreateListingDataAccessInterface, searchListingDataAccessInterface {
    private final User currentUser;
    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private int nextId = 1;

    public InMemoryMarketplaceDataAccessObject(User currentUser) {
        this.currentUser = currentUser;
    }

    @Override
    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    @Override
    public synchronized void saveListing(Listing listing) throws IOException {
        if (currentUser == null || listing.getSeller() != currentUser) {
            throw new IOException("The active seller does not own this listing.");
        }
        if (listing.getId() != 0) {
            throw new IOException("The listing already has an ID.");
        }

        listing.setId(nextId++);
        currentUser.addListing(listing);
        listings.put(listing.getId(), listing);
    }

    public synchronized Optional<Listing> findListing(int listingId) {
        return Optional.ofNullable(listings.get(listingId));
    }

    @Override
    public synchronized ArrayList<Listing> findListingsByKeyword(String userInput) {
        String keyword = userInput == null ? "" : userInput.trim().toLowerCase(Locale.ROOT);
        ArrayList<Listing> matches = new ArrayList<>();
        for (Listing listing : listings.values()) {
            if (matchesKeyword(listing, keyword)) {
                matches.add(listing);
            }
        }
        return matches;
    }

    private static boolean matchesKeyword(Listing listing, String keyword) {
        if (keyword.isEmpty()) {
            return true;
        }
        String name = listing.getName() == null ? "" : listing.getName().toLowerCase(Locale.ROOT);
        String description = listing.getDescription() == null
                ? "" : listing.getDescription().toLowerCase(Locale.ROOT);
        for (String term : keyword.split("\\s+")) {
            if (name.contains(term) || description.contains(term)) {
                return true;
            }
        }
        return false;
    }
}
