package data_access.ViewListingDetails;

import Entities.Listing;
import database.SupabaseTableOperations;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SupabaseViewListingDetailsDataAccessObjectTest {
    private static class Tables implements SupabaseTableOperations {
        String listing = "[{\"id\":7,\"name\":\"Book\",\"price\":12.5,\"seller_id\":\"seller-1\",\"status\":\"active\"}]";
        boolean fail;
        int calls;
        public String select(String table, Map<String, String> query, String token) throws IOException {
            calls++;
            if (fail) throw new IOException("offline");
            assertNull(token);
            assertEquals("*", query.get("select"));
            switch (table) {
                case "listings":
                    assertEquals("eq.7", query.get("id"));
                    return listing;
                case "profiles":
                    assertEquals("eq.seller-1", query.get("id"));
                    return "[{\"username\":\"seller\",\"first_name\":\"Sam\",\"last_name\":\"Lee\"}]";
                case "listing_images":
                    assertEquals("eq.7", query.get("listing_id"));
                    return "[{\"storage_path\":\"other.jpg\",\"is_main\":false},{\"storage_path\":\"cover.jpg\",\"is_main\":true}]";
                case "reviews":
                    assertEquals("eq.seller-1", query.get("reviewee_id"));
                    return "[{\"id\":1,\"listing_id\":2,\"star_rating\":4},{\"id\":2,\"listing_id\":3,\"star_rating\":5}]";
                default: throw new AssertionError(table);
            }
        }
        public String insert(String t, Map<String, ?> v, String a) { throw new AssertionError(); }
        public String update(String t, Map<String, ?> v, Map<String, String> f, String a) { throw new AssertionError(); }
        public String delete(String t, Map<String, String> f, String a) { throw new AssertionError(); }
    }

    @Test void retrievesListingSellerImagesAndRating() {
        Tables tables = new Tables();
        Listing listing = new SupabaseViewListingDetailsDataAccessObject(tables, null).getListingByID(7);
        assertEquals("Book", listing.getName());
        assertEquals(12.5, listing.getPrice());
        assertEquals("Sam", listing.getSeller().getFirstName());
        assertEquals(4.5f, listing.getSeller().getUserRating());
        assertNull(listing.getSeller().getPassword());
        assertEquals("cover.jpg", listing.getMainImage());
        assertEquals(2, listing.getImageGallery().size());
        assertEquals(4, tables.calls);
    }

    @Test void missingListingReturnsNullWithoutOtherQueries() {
        Tables tables = new Tables();
        tables.listing = "[]";
        assertNull(new SupabaseViewListingDetailsDataAccessObject(tables, null).getListingByID(7));
        assertEquals(1, tables.calls);
    }

    @Test void failureIsNotTreatedAsMissingListing() {
        Tables tables = new Tables();
        tables.fail = true;
        assertThrows(IllegalStateException.class,
                () -> new SupabaseViewListingDetailsDataAccessObject(tables, null).getListingByID(7));
    }

    @Test void rejectsInvalidResponse() {
        for (String response : new String[]{"{}", "[1]", "not json"}) {
            Tables tables = new Tables();
            tables.listing = response;
            assertThrows(IllegalStateException.class,
                    () -> new SupabaseViewListingDetailsDataAccessObject(tables, null).getListingByID(7));
        }
    }
}
