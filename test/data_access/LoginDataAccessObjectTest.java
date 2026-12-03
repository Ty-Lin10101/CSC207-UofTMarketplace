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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link LoginDataAccessObject}, using a local stand-in for Supabase Auth.
 */
final class LoginDataAccessObjectTest {
    private HttpServer auth;
    private int signInStatus = 200;
    private int logoutCalls;
    private SupabaseUserSession session;
    private FakeProfiles profiles;
    private LoginDataAccessObject dao;

    @BeforeEach
    void setUp() throws IOException {
        auth = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        auth.createContext("/auth/v1/token", exchange -> {
            if (signInStatus == 200) {
                respond(exchange, 200, "{\"access_token\":\"token-1\",\"user\":{\"id\":\"uuid-1\","
                        + "\"email\":\"demo@utoronto.ca\"}}");
            }
            else {
                respond(exchange, signInStatus, "{\"message\":\"nope\"}");
            }
        });
        auth.createContext("/auth/v1/logout", exchange -> {
            logoutCalls++;
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        auth.start();
        session = new SupabaseUserSession("http://127.0.0.1:" + auth.getAddress().getPort(), "key");
        profiles = new FakeProfiles();
        dao = new LoginDataAccessObject(profiles, session);
    }

    @AfterEach
    void tearDown() {
        auth.stop(0);
    }

    @Test
    void correctCredentialsReturnTheProfile() throws IOException {
        profiles.rows = "[{\"username\":\"demo\",\"first_name\":\"Demo\",\"last_name\":\"Seller\","
                + "\"profile_image\":null,\"bio\":\"Hi \\\"there\\\"\",\"campus\":\"St. George\"}]";

        User user = dao.authenticate("demo@utoronto.ca", "CampusDemo1!");

        assertEquals("demo", user.getUsername());
        assertEquals("Demo", user.getFirstName());
        assertEquals("Seller", user.getLastName());
        assertEquals("demo@utoronto.ca", user.getEmail());
        assertEquals("", user.getProfileImage());
        assertEquals("Hi \"there\"", user.getBio());
        assertEquals("St. George", user.getCampus());
        assertSame(user, session.getCurrentUser());
        assertEquals("eq.uuid-1", profiles.query.get("id"));
        assertEquals("token-1", profiles.token);
    }

    @Test
    void wrongPasswordReturnsNull() throws IOException {
        for (int status : new int[] {400, 401}) {
            signInStatus = status;
            assertNull(dao.authenticate("demo@utoronto.ca", "wrong"));
        }
        assertFalse(session.isSignedIn());
    }

    @Test
    void serverErrorIsReported() {
        signInStatus = 500;
        assertThrows(IOException.class, () -> dao.authenticate("demo@utoronto.ca", "CampusDemo1!"));
    }

    @Test
    void accountWithoutAProfileIsSignedOut() throws IOException {
        profiles.rows = "[]";
        assertNull(dao.authenticate("demo@utoronto.ca", "CampusDemo1!"));
        assertFalse(session.isSignedIn());
        assertEquals(1, logoutCalls);
    }

    @Test
    void profileLookupFailureSignsOutAndReports() {
        profiles.fails = true;
        assertThrows(IOException.class, () -> dao.authenticate("demo@utoronto.ca", "CampusDemo1!"));
        assertFalse(session.isSignedIn());
    }

    @Test
    void setCurrentUsernameUpdatesTheSession() {
        dao.setCurrentUsername("demo");
        assertEquals("demo", session.getCurrentUsername());
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /** Returns canned profile rows and records the query. */
    private static final class FakeProfiles implements SupabaseTableOperations {
        private String rows = "[]";
        private boolean fails;
        private Map<String, String> query;
        private String token;

        @Override
        public String select(String table, Map<String, String> queryParameters, String accessToken)
                throws IOException {
            assertEquals("profiles", table);
            if (fails) {
                throw new IOException("offline");
            }
            query = queryParameters;
            token = accessToken;
            return rows;
        }

        @Override
        public String insert(String table, Map<String, ?> values, String accessToken) {
            throw new AssertionError("Logging in must not insert rows");
        }

        @Override
        public String update(String table, Map<String, ?> values, Map<String, String> filters, String accessToken) {
            throw new AssertionError("Logging in must not update rows");
        }

        @Override
        public String delete(String table, Map<String, String> filters, String accessToken) {
            throw new AssertionError("Logging in must not delete rows");
        }
    }
}
