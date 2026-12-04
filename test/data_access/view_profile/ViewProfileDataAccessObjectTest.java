package data_access.view_profile;

import Entities.Listing;
import Entities.User;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks the Supabase requests made for Use Case 3, without a network connection.
 *
 * @author Tony Lin
 */
final class ViewProfileDataAccessObjectTest {
    private final SupabaseUserSession signedOut = new SupabaseUserSession("https://example.supabase.co", "key");

    @Test
    void readsTheProfileAndTheSellersListings() throws IOException {
        FakeTables tables = new FakeTables();
        tables.profiles = "[{\"id\":\"uuid-1\",\"username\":\"demo\",\"first_name\":\"Demo\",\"last_name\":\"Seller\","
                + "\"profile_image\":null,\"bio\":\"Books\",\"campus\":\"St. George\"}]";
        tables.listings = "[{\"id\":7,\"name\":\"Lamp\",\"price\":12.5,\"status\":\"Active\"},"
                + "{\"id\":8,\"name\":\"Desk\",\"price\":40,\"status\":\"Sold\"}]";
        tables.reviews = "[{\"id\":1,\"star_rating\":5,\"description\":\"Easy pickup\"},{\"id\":2,\"star_rating\":4}]";

        User user = new ViewProfileDataAccessObject(tables, signedOut).getUser(" Demo ");

        assertEquals("demo", user.getUsername());
        assertEquals("Demo", user.getFirstName());
        assertEquals("", user.getProfileImage());
        assertEquals("St. George", user.getCampus());
        assertEquals(2, user.getListings().size());
        assertEquals(Listing.Status.Sold, user.getListings().get(1).getStatus());
        assertEquals(12.5, user.getListings().get(0).getPrice());
        assertEquals("eq.demo", tables.queries.get(0).get("username"));
        assertEquals("eq.uuid-1", tables.queries.get(1).get("seller_id"));
        assertEquals("eq.uuid-1", tables.queries.get(2).get("reviewee_id"));
        assertEquals(4.5f, user.getUserRating());
        assertEquals("Easy pickup", user.getReviews().get(0).getDescription());
        assertEquals("", user.getReviews().get(1).getDescription());
        assertNull(tables.tokens.get(0));
    }

    @Test
    void returnsNullForAMissingAccount() throws IOException {
        FakeTables tables = new FakeTables();
        tables.profiles = "[]";
        assertNull(new ViewProfileDataAccessObject(tables, signedOut).getUser("ghost"));
        assertEquals(1, tables.queries.size());
    }

    @Test
    void reportsBadResponsesAsIoErrors() {
        FakeTables tables = new FakeTables();
        tables.profiles = "{\"message\":\"oops\"}";
        assertThrows(IOException.class, () -> new ViewProfileDataAccessObject(tables, signedOut).getUser("demo"));
    }

    /** Records reads and returns canned rows. */
    private static final class FakeTables implements SupabaseTableOperations {
        private final List<Map<String, String>> queries = new ArrayList<>();
        private final List<String> tokens = new ArrayList<>();
        private String profiles = "[]";
        private String listings = "[]";
        private String reviews = "[]";

        @Override
        public String select(String table, Map<String, String> query, String token) {
            queries.add(query);
            tokens.add(token);
            if ("profiles".equals(table)) {
                return profiles;
            }
            if ("reviews".equals(table)) {
                return reviews;
            }
            return listings;
        }

        @Override
        public String insert(String table, Map<String, ?> values, String token) {
            throw new AssertionError("Viewing a profile must not write");
        }

        @Override
        public String update(String table, Map<String, ?> values, Map<String, String> filters, String token) {
            throw new AssertionError("Viewing a profile must not write");
        }

        @Override
        public String delete(String table, Map<String, String> filters, String token) {
            throw new AssertionError("Viewing a profile must not write");
        }
    }
}
