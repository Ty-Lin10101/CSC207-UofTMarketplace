package data_access.edit_profile;

import Entities.UserProfile;
import com.sun.net.httpserver.HttpServer;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the Supabase requests made for Use Case 4, using a local stand-in for Supabase Auth.
 *
 * @author Tony Lin
 */
final class EditProfileDataAccessObjectTest {
    private HttpServer auth;
    private SupabaseUserSession session;

    @BeforeEach
    void signIn() throws IOException {
        auth = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        auth.createContext("/auth/v1/token", exchange -> {
            byte[] body = ("{\"access_token\":\"token-1\",\"user\":{\"id\":\"uuid-1\","
                    + "\"email\":\"demo@utoronto.ca\"}}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        auth.start();
        session = new SupabaseUserSession("http://127.0.0.1:" + auth.getAddress().getPort(), "key");
        session.signIn("demo@utoronto.ca", "secret");
        session.setCurrentUsername("demo");
    }

    @AfterEach
    void stop() {
        auth.stop(0);
    }

    @Test
    void updatesOnlyTheSignedInUsersOwnRow() throws IOException {
        FakeTables tables = new FakeTables("[{\"username\":\"demo\"}]");
        boolean saved = new EditProfileDataAccessObject(tables, session).updateProfile("demo",
                new UserProfile("New", "Name", "pic.png", "Hi", "Mississauga"));

        assertTrue(saved);
        assertEquals(Map.of("id", "eq.uuid-1", "username", "eq.demo"), tables.filters);
        assertEquals("token-1", tables.token);
        assertEquals("New", tables.values.get("first_name"));
        assertEquals("Mississauga", tables.values.get("campus"));
        assertEquals(5, tables.values.size());
        assertEquals("demo", session.getCurrentUsername());
    }

    @Test
    void reportsAMissingRowAsUnavailable() throws IOException {
        FakeTables tables = new FakeTables("[]");
        assertFalse(new EditProfileDataAccessObject(tables, session).updateProfile("demo",
                new UserProfile("New", "", "", "", "St. George")));
    }

    @Test
    void refusesToSaveWhenSignedOut() {
        SupabaseUserSession signedOut = new SupabaseUserSession("https://example.supabase.co", "key");
        assertThrows(IOException.class, () -> new EditProfileDataAccessObject(new FakeTables("[]"), signedOut)
                .updateProfile("demo", new UserProfile("New", "", "", "", "St. George")));
    }

    @Test
    void readsTheCurrentProfile() throws IOException {
        FakeTables tables = new FakeTables("[]");
        tables.selectResult = "[{\"username\":\"demo\",\"first_name\":\"Demo\",\"last_name\":\"Seller\","
                + "\"profile_image\":\"\",\"bio\":null,\"campus\":\"St. George\"}]";
        assertEquals("Seller", new EditProfileDataAccessObject(tables, session).getUser("demo").getLastName());
    }

    /** Records the update request and returns canned rows. */
    private static final class FakeTables implements SupabaseTableOperations {
        private final String updateResult;
        private String selectResult = "[]";
        private Map<String, ?> values;
        private Map<String, String> filters;
        private String token;

        FakeTables(String updateResult) {
            this.updateResult = updateResult;
        }

        @Override
        public String select(String table, Map<String, String> query, String accessToken) {
            return selectResult;
        }

        @Override
        public String insert(String table, Map<String, ?> rowValues, String accessToken) {
            throw new AssertionError("Editing a profile must not insert rows");
        }

        @Override
        public String update(String table, Map<String, ?> rowValues, Map<String, String> rowFilters,
                             String accessToken) {
            assertEquals("profiles", table);
            values = rowValues;
            filters = rowFilters;
            token = accessToken;
            return updateResult;
        }

        @Override
        public String delete(String table, Map<String, String> rowFilters, String accessToken) {
            throw new AssertionError("Editing a profile must not delete rows");
        }
    }
}
