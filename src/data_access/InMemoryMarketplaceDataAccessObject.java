package data_access;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import entity.Listing;
import entity.User;
import use_case.bookmark_listing.BookmarkListingDataAccessInterface;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.login.LoginUserDataAccessInterface;
import use_case.logout.LogoutDataAccessInterface;
import use_case.search_listings.SearchListingsDataAccessInterface;
import use_case.signup.SignupUserDataAccessInterface;
import use_case.view_listing_details.ViewListingDetailsDataAccessInterface;

/**
 * One in-memory store shared by every use case, so a listing created by one user
 * can be searched, opened and bookmarked by another. Data lasts until the app closes.
 */
public final class InMemoryMarketplaceDataAccessObject implements
        SignupUserDataAccessInterface,
        LoginUserDataAccessInterface,
        LogoutDataAccessInterface,
        CreateListingDataAccessInterface,
        SearchListingsDataAccessInterface,
        ViewListingDetailsDataAccessInterface,
        BookmarkListingDataAccessInterface {

    private final Map<String, User> usersByUsername = new LinkedHashMap<>();
    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private String currentUsername;
    private int nextListingId = 1;

    @Override
    public synchronized boolean existsByUsername(String username) {
        return username != null && usersByUsername.containsKey(normalize(username));
    }

    @Override
    public synchronized boolean existsByEmail(String email) {
        return getByEmail(email) != null;
    }

    @Override
    public synchronized void save(User user) {
        usersByUsername.put(normalize(user.getUsername()), user);
    }

    @Override
    public synchronized User getByEmail(String email) {
        User match = null;
        if (email != null) {
            final String wanted = normalize(email);
            for (User user : usersByUsername.values()) {
                if (user.getEmail() != null && normalize(user.getEmail()).equals(wanted)) {
                    match = user;
                    break;
                }
            }
        }
        return match;
    }

    @Override
    public synchronized void setCurrentUsername(String username) {
        if (username == null) {
            currentUsername = null;
        }
        else {
            currentUsername = normalize(username);
        }
    }

    @Override
    public synchronized String getCurrentUsername() {
        return currentUsername;
    }

    @Override
    public synchronized User getUser(String username) {
        if (username == null) {
            return null;
        }
        return usersByUsername.get(normalize(username));
    }

    @Override
    public synchronized void saveUser(User user) {
        save(user);
    }

    @Override
    public synchronized Optional<User> getCurrentUser() {
        return Optional.ofNullable(getUser(currentUsername));
    }

    @Override
    public synchronized void saveListing(Listing listing) throws IOException {
        final User seller = listing.getSeller();
        if (seller == null || getUser(seller.getUsername()) != seller) {
            throw new IOException("The listing's seller doesn't have an account.");
        }
        if (listing.getId() != 0) {
            throw new IOException("The listing already has an ID.");
        }
        listing.setId(nextListingId);
        nextListingId++;
        seller.addListing(listing);
        listings.put(listing.getId(), listing);
    }

    @Override
    public synchronized Listing getListing(int listingId) {
        return listings.get(listingId);
    }

    @Override
    public synchronized Listing getListingById(int listingId) {
        return getListing(listingId);
    }

    @Override
    public synchronized boolean isBookmarkedByCurrentUser(int listingId) {
        final User user = getUser(currentUsername);
        final Listing listing = listings.get(listingId);
        return user != null && listing != null && user.hasBookmark(listing);
    }

    @Override
    public synchronized List<Listing> findListingsByKeyword(String keyword) {
        String wanted = "";
        if (keyword != null) {
            wanted = normalize(keyword);
        }
        final List<Listing> matches = new ArrayList<>();
        for (Listing listing : listings.values()) {
            if (wanted.isEmpty() || searchableText(listing).contains(wanted)) {
                matches.add(listing);
            }
        }
        return matches;
    }

    private static String searchableText(Listing listing) {
        final StringBuilder text = new StringBuilder();
        text.append(listing.getName()).append(' ').append(listing.getDescription());
        for (String category : listing.getCategories()) {
            text.append(' ').append(category);
        }
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
