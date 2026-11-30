package data_access.supabase;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import use_case.bookmark_listing.BookmarkRepository;
import use_case.view_bookmarks.BookmarkedListingData;

/** UC9 and UC10 use the same signed-in database session. */
public final class SupabaseBookmarkDataAccess implements BookmarkRepository {
    private final MarketplaceSession session;

    public SupabaseBookmarkDataAccess(MarketplaceSession session) {
        this.session = session;
    }

    @Override
    public boolean isSignedIn() {
        return session.isSignedIn();
    }

    @Override
    public Boolean toggleBookmark(int listingId) throws IOException {
        Object result = session.call("toggle_my_bookmark", Map.of("p_listing_id", listingId));
        if (result == null || result instanceof Boolean) {
            return (Boolean) result;
        }
        throw new IOException("Unexpected response to bookmark update.");
    }

    @Override
    public List<BookmarkedListingData> getBookmarks() throws IOException {
        List<BookmarkedListingData> bookmarks = new ArrayList<>();
        for (Map<?, ?> row : session.rows("my_bookmarked_listings", Map.of())) {
            Object id = row.get("listing_id");
            Object name = row.get("title");
            Object price = row.get("price");
            if (!(id instanceof BigDecimal) || !(name instanceof String) || !(price instanceof BigDecimal)) {
                throw new IOException("Invalid bookmarked listing.");
            }
            try {
                bookmarks.add(new BookmarkedListingData(((BigDecimal) id).intValueExact(),
                        (String) name, ((BigDecimal) price).doubleValue()));
            } catch (ArithmeticException e) {
                throw new IOException("Invalid listing ID.", e);
            }
        }
        return bookmarks;
    }
}
