package data_access.supabase;

import database.SupabaseTable;
import database.SupabaseTableOperations;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import use_case.bookmark_listing.BookmarkRepository;
import use_case.view_bookmarks.BookmarkedListingData;

/** UC9 and UC10 operate on bookmark rows belonging to the signed-in profile. */
public final class SupabaseBookmarkDataAccess implements BookmarkRepository {
    private static final int PAGE_SIZE = 100;
    private final MarketplaceSession session;
    private final SupabaseTable bookmarks;
    private final SupabaseTable listings;

    public SupabaseBookmarkDataAccess(SupabaseTableOperations client, MarketplaceSession session) {
        this.session = session;
        bookmarks = new SupabaseTable(client, "bookmarks");
        listings = new SupabaseTable(client, "listings");
    }

    @Override
    public boolean isSignedIn() {
        return session.isSignedIn();
    }

    @Override
    public synchronized Boolean toggleBookmark(int listingId) throws IOException {
        String token = requireAccessToken();
        String profileId = session.getProfileId();
        Map<String, String> match = Map.of("user_id", "eq." + profileId, "listing_id", "eq." + listingId);
        if (rows(listings.select(Map.of("select", "id", "id", "eq." + listingId), token)).isEmpty()) {
            return null;
        }
        if (isBookmarked(listingId)) {
            requireOneRow(bookmarks.delete(match, token));
            return false;
        }
        requireOneRow(bookmarks.insert(Map.of("user_id", profileId, "listing_id", listingId), token));
        return true;
    }

    public boolean isBookmarked(int listingId) throws IOException {
        String token = requireAccessToken();
        Map<String, String> query = Map.of("select", "listing_id",
                "user_id", "eq." + session.getProfileId(), "listing_id", "eq." + listingId);
        return !rows(bookmarks.select(query, token)).isEmpty();
    }

    @Override
    public List<BookmarkedListingData> getBookmarks() throws IOException {
        String token = requireAccessToken();
        Map<String, String> query = new HashMap<>(Map.of(
                "select", "listing_id,listings!inner(id,name,price," + SupabaseListingThumbnail.EMBED + ")",
                "listings.listing_images.order", SupabaseListingThumbnail.ORDER,
                "listings.listing_images.limit", "1",
                "user_id", "eq." + session.getProfileId(), "order", "created_at.asc,listing_id.asc",
                "limit", String.valueOf(PAGE_SIZE)));
        List<BookmarkedListingData> result = new ArrayList<>();
        while (true) {
            query.put("offset", String.valueOf(result.size()));
            List<?> page = rows(bookmarks.select(query, token));
            for (Object bookmark : page) {
                result.add(readListing(bookmark));
            }
            if (page.size() < PAGE_SIZE) {
                return result;
            }
        }
    }

    private static BookmarkedListingData readListing(Object row) throws IOException {
        if (!(row instanceof Map) || !(((Map<?, ?>) row).get("listings") instanceof Map)) {
            throw new IOException("Expected a joined listing in the bookmark response.");
        }
        Map<?, ?> listing = (Map<?, ?>) ((Map<?, ?>) row).get("listings");
        Object id = listing.get("id");
        Object name = listing.get("name");
        Object price = listing.get("price");
        if (!(id instanceof BigDecimal) || !(name instanceof String) || !(price instanceof BigDecimal)) {
            throw new IOException("Invalid bookmarked listing.");
        }
        try {
            return new BookmarkedListingData(((BigDecimal) id).intValueExact(), (String) name,
                    ((BigDecimal) price).doubleValue(), SupabaseListingThumbnail.storagePath(listing));
        } catch (ArithmeticException e) {
            throw new IOException("Invalid listing ID.", e);
        }
    }

    private String requireAccessToken() throws IOException {
        if (!isSignedIn()) {
            throw new IOException("Sign in before accessing bookmarks.");
        }
        return session.getAccessToken();
    }

    private static void requireOneRow(String response) throws IOException {
        if (rows(response).size() != 1) {
            throw new IOException("The bookmark change was not confirmed.");
        }
    }

    private static List<?> rows(String response) throws IOException {
        try {
            Object parsed = Json.parse(response);
            if (parsed instanceof List) {
                return (List<?>) parsed;
            }
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid bookmark response.", e);
        }
        throw new IOException("Expected database rows.");
    }
}
