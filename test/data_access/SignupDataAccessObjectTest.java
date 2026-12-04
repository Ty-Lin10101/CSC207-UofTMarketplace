package data_access;

import Entities.User;
import com.sun.net.httpserver.HttpExchange;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link SignupDataAccessObject}, using a local stand-in for Supabase Auth.
 */
final class SignupDataAccessObjectTest {
    private HttpServer auth;
    private int logoutCalls;
    private SupabaseUserSession session;
    private FakeProfiles profiles;
    private SignupDataAccessObject dao;

    @BeforeEach
    void setUp() throws IOException {
        auth = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        auth.createContext("/auth/v1/signup", exchange -> respond(exchange, 200,
                "{\"access_token\":\"token-1\",\"user\":{\"id\":\"uuid-1\",\"email\":\"tony@utoronto.ca\"}}"));
        auth.createContext("/auth/v1/logout", exchange -> {
            logoutCalls++;
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        auth.start();
        session = new SupabaseUserSession("http://127.0.0.1:" + auth.getAddress().getPort(), "key");
        profiles = new FakeProfiles();
        dao = new SignupDataAccessObject(profiles, session);
    }

    @AfterEach
    void tearDown() {
        auth.stop(0);
    }

    @Test
    void existsByUsernameLooksUpTheLowercaseUsername() throws IOException {
        profiles.rows = "[{\"username\":\"tony\"}]";
        assertTrue(dao.existsByUsername("Tony"));
        assertEquals("eq.tony", profiles.query.get("username"));

        profiles.rows = "[]";
        assertFalse(dao.existsByUsername("nobody"));
    }

    @Test
    void emailUniquenessIsLeftToSupabaseAuth() throws IOException {
        assertFalse(dao.existsByEmail("tony@utoronto.ca"));
    }

    @Test
    void createAccountSignsUpAndSavesTheProfile() throws IOException {
        User user = user();
        dao.createAccount(user, "StrongPass1!");

        assertEquals("uuid-1", profiles.inserted.get("id"));
        assertEquals("tony_l", profiles.inserted.get("username"));
        assertEquals("Tony", profiles.inserted.get("first_name"));
        assertEquals("St. George", profiles.inserted.get("campus"));
        assertEquals("token-1", profiles.token);
        assertSame(user, session.getCurrentUser());
    }

    @Test
    void failedProfileInsertSignsBackOut() {
        profiles.insertFails = true;
        assertThrows(IOException.class, () -> dao.createAccount(user(), "StrongPass1!"));
        assertFalse(session.isSignedIn());
        assertEquals(1, logoutCalls);
    }

    @Test
    void saveNeedsASignedInUser() {
        assertThrows(IOException.class, () -> dao.save(user()));
    }

    @Test
    void setCurrentUsernameUpdatesTheSession() {
        dao.setCurrentUsername("tony_l");
        assertEquals("tony_l", session.getCurrentUsername());
    }

    private static User user() {
        return new User("Tony", "Lin", "Tony_L", "tony@utoronto.ca", null, "", "", "St. George");
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /** Records reads and inserts on the profiles table. */
    private static final class FakeProfiles implements SupabaseTableOperations {
        private String rows = "[]";
        private boolean insertFails;
        private Map<String, String> query;
        private Map<String, ?> inserted;
        private String token;

        @Override
        public String select(String table, Map<String, String> queryParameters, String accessToken) {
            assertEquals("profiles", table);
            query = queryParameters;
            return rows;
        }

        @Override
        public String insert(String table, Map<String, ?> values, String accessToken) throws IOException {
            assertEquals("profiles", table);
            if (insertFails) {
                throw new IOException("insert failed");
            }
            inserted = values;
            token = accessToken;
            return "[]";
        }

        @Override
        public String update(String table, Map<String, ?> values, Map<String, String> filters, String accessToken) {
            throw new AssertionError("Signing up must not update rows");
        }

        @Override
        public String delete(String table, Map<String, String> filters, String accessToken) {
            throw new AssertionError("Signing up must not delete rows");
        }
    }
}
