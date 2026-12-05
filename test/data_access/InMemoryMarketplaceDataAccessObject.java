package data_access;

import Entities.Listing;
import Entities.User;
import use_case.CurrentUserDataAccessInterface;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.deleteListing.DeleteListingDataAccessInterface;
import use_case.searchListings.searchListingDataAccessInterface;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Shares listing state between offline create, search, draft, and delete tests. */
public final class InMemoryMarketplaceDataAccessObject implements CurrentUserDataAccessInterface,
        CreateListingDataAccessInterface, DeleteListingDataAccessInterface, searchListingDataAccessInterface {
    private User currentUser;
    private final Map<String, User> users = new LinkedHashMap<>();
    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private int nextId = 1;

    public InMemoryMarketplaceDataAccessObject(User currentUser) {
        this.currentUser = currentUser;
        if (currentUser != null) {
            save(currentUser);
        }
    }

    @Override
    public synchronized Optional<User> getCurrentUser() {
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

    @Override
    public synchronized String getCurrentUsername() {
        return currentUser == null ? null : currentUser.getUsername();
    }

    public synchronized void setCurrentUsername(String username) {
        currentUser = username == null ? null : users.get(username);
    }

    public synchronized void save(User user) {
        users.put(user.getUsername(), user);
    }

    public synchronized Listing getListing(int listingId) {
        return listings.get(listingId);
    }

    @Override
    public synchronized ArrayList<Listing> findListingsByKeyword(String keyword) {
        String term = keyword.toLowerCase(Locale.ROOT);
        ArrayList<Listing> matches = new ArrayList<>();
        for (Listing item : listings.values()) {
            if (item.getName().toLowerCase(Locale.ROOT).contains(term)
                    || item.getDescription().toLowerCase(Locale.ROOT).contains(term)) {
                matches.add(item);
            }
        }
        return matches;
    }

    @Override
    public synchronized boolean deleteListing(int listingId) {
        Listing listing = listings.get(listingId);
        if (currentUser == null || listing == null || listing.getSeller() == null
                || !currentUser.getUsername().equals(listing.getSeller().getUsername())) {
            return false;
        }

        listings.remove(listingId);
        listing.getSeller().removeListing(listing);
        return true;
    }
}
