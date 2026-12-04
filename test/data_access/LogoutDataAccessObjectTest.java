package data_access;

import Entities.User;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import database.SupabaseUserSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link LogoutDataAccessObject}, using a local stand-in for Supabase Auth.
 */
final class LogoutDataAccessObjectTest {
    private HttpServer auth;
    private int logoutCalls;
    private String logoutToken;
    private SupabaseUserSession session;
    private LogoutDataAccessObject dao;

    @BeforeEach
    void setUp() throws IOException {
        auth = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        auth.createContext("/auth/v1/token", exchange -> respond(exchange,
                "{\"access_token\":\"token-1\",\"user\":{\"id\":\"uuid-1\",\"email\":\"demo@utoronto.ca\"}}"));
        auth.createContext("/auth/v1/logout", exchange -> {
            logoutCalls++;
            logoutToken = exchange.getRequestHeaders().getFirst("Authorization");
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        auth.start();
        session = new SupabaseUserSession("http://127.0.0.1:" + auth.getAddress().getPort(), "key");
        dao = new LogoutDataAccessObject(session);
    }

    @AfterEach
    void tearDown() {
        auth.stop(0);
    }

    @Test
    void readsTheSignedInUsername() {
        session.setCurrentUsername("demo");
        assertEquals("demo", dao.getCurrentUsername());
    }

    @Test
    void settingAUsernameKeepsTheSession() {
        dao.setCurrentUsername("demo");
        assertEquals("demo", session.getCurrentUsername());
    }

    @Test
    void settingNoUsernameClearsTheSession() throws IOException {
        session.signIn("demo@utoronto.ca", "CampusDemo1!");
        session.setCurrentUser(new User("Demo", "Seller", "demo", "demo@utoronto.ca", null, "", "", ""));

        dao.setCurrentUsername(null);

        assertNull(session.getCurrentUsername());
        assertNull(session.getCurrentUser());
        assertFalse(session.isSignedIn());
    }

    @Test
    void logoutSignsOutOfSupabase() throws IOException {
        session.signIn("demo@utoronto.ca", "CampusDemo1!");
        assertTrue(session.isSignedIn());

        dao.logout();

        assertEquals(1, logoutCalls);
        assertEquals("Bearer token-1", logoutToken);
        assertFalse(session.isSignedIn());
        assertNull(dao.getCurrentUsername());
    }

    @Test
    void logoutWhenSignedOutSkipsTheRequest() throws IOException {
        dao.logout();
        assertEquals(0, logoutCalls);
    }

    private static void respond(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
