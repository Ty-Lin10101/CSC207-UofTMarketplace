package data_access;

import Entities.Listing;
import Entities.User;
import Entities.UserProfile;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.edit_profile.EditProfileDataAccessInterface;
import use_case.login.LoginUserDataAccessInterface;
import use_case.searchListings.searchListingDataAccessInterface;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.view_profile.ViewProfileDataAccessInterface;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class InMemoryMarketplaceDataAccessObject extends UserBookmarkRepository
        implements CreateListingDataAccessInterface, SignupUserDataAccessInterface, LoginUserDataAccessInterface,
        searchListingDataAccessInterface, ViewProfileDataAccessInterface, EditProfileDataAccessInterface {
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

    public synchronized Optional<Listing> findListing(int listingId) {
        return Optional.ofNullable(listings.get(listingId));
    }

    @Override
    public synchronized String getCurrentUsername() {
        return currentUser == null ? null : currentUser.getUsername();
    }

    @Override
    public synchronized void setCurrentUsername(String username) {
        currentUser = username == null ? null : users.get(username);
    }

    @Override
    public synchronized User getUser(String username) {
        return users.get(username);
    }

    @Override
    public synchronized boolean updateProfile(String username, UserProfile profile) {
        User user = users.get(username);
        if (user == null) {
            return false;
        }
        user.setProfile(profile);
        return true;
    }

    public User getByEmail(String email) {
        for (User user : users.values()) {
            if (email.equalsIgnoreCase(user.getEmail())) {
                return user;
            }
        }
        return null;
    }

    @Override
    public User authenticate(String email, String password) {
        User user = getByEmail(email);
        return user != null && user.matchesPassword(password) ? user : null;
    }

    @Override
    public boolean existsByEmail(String email) {
        return getByEmail(email) != null;
    }

    @Override
    public boolean existsByUsername(String username) {
        return users.containsKey(username);
    }

    @Override
    public void save(User user) {
        users.put(user.getUsername(), user);
    }

    @Override
    public void saveUser(User user) {
        save(user);
    }

    @Override
    public synchronized boolean updateProfile(String username, Entities.UserProfile profile) {
        User user = users.get(username);
        if (user == null || profile == null) {
            return false;
        }
        user.setProfile(profile);
        return true;
    }

    @Override
    public Listing getListing(int id) {
        return findListing(id).orElse(null);
    }

    public synchronized Listing getListingByID(int listingId) {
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


    public synchronized boolean deleteListingForCurrentUser(int listingId) {
        Listing listing = listings.get(listingId);
        if (currentUser == null || listing == null || listing.getSeller() == null
                || !currentUser.getUsername().equals(listing.getSeller().getUsername())) {
            return false;
        }

        listings.remove(listingId);
        listing.getSeller().removeListing(listing);
        for (User user : users.values()) {
            for (Listing bookmarked : new ArrayList<>(user.getBookmarks())) {
                if (bookmarked.getId() == listingId) {
                    user.removeBookmark(bookmarked);
                }
            }
        }
        return true;
    }
}
