package database;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SupabaseUserSessionTest {
    @Test
    void managesSignInSignOutAndProtectedDaoRequests() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> authRequestBody = new AtomicReference<>();
        AtomicReference<String> authApiKey = new AtomicReference<>();
        AtomicReference<String> restAuthorization = new AtomicReference<>();
        AtomicReference<String> restApiKey = new AtomicReference<>();
        AtomicReference<String> logoutAuthorization = new AtomicReference<>();
        AtomicReference<Integer> loginStatus = new AtomicReference<>(200);
        AtomicReference<Integer> logoutStatus = new AtomicReference<>(204);

        server.createContext("/auth/v1/token", exchange -> {
            authRequestBody.set(readBody(exchange));
            authApiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            if (loginStatus.get() != 200) {
                respond(exchange, loginStatus.get(), "{\"message\":\"invalid credentials\"}");
            }
            else {
                respond(exchange, 200,
                        "{\"access_token\":\"session-token\","
                                + "\"token_type\":\"bearer\","
                                + "\"user\":{\"id\":\"user-123\",\"email\":\"student@utoronto.ca\"}}");
            }
        });
        server.createContext("/auth/v1/logout", exchange -> {
            logoutAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(logoutStatus.get(), -1);
            exchange.close();
        });
        server.createContext("/rest/v1/listings", exchange -> {
            restAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            restApiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            respond(exchange, 200, "[{\"id\":42}]");
        });

        server.start();
        try {
            String projectUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            SupabaseUserSession session = new SupabaseUserSession(projectUrl, "test-publishable-key");

            session.signIn(" student@utoronto.ca ", "pass\"word");
            assertTrue(session.isSignedIn());
            assertEquals("session-token", session.accessToken().orElseThrow());
            assertEquals("user-123", session.userId().orElseThrow());
            assertEquals("student@utoronto.ca", session.email().orElseThrow());
            assertTrue(authRequestBody.get().contains("\"email\":\"student@utoronto.ca\""));
            assertTrue(authRequestBody.get().contains("\"password\":\"pass\\\"word\""));
            assertEquals("test-publishable-key", authApiKey.get());

            SupabaseRestClient restClient = new SupabaseRestClient(projectUrl, "test-publishable-key");
            SupabaseTable listings = new SupabaseTable(restClient, "listings");
            MockListingsDao dao = new MockListingsDao(listings, session);
            assertEquals("[{\"id\":42}]", dao.findListings());
            assertEquals("Bearer session-token", restAuthorization.get());
            assertEquals("test-publishable-key", restApiKey.get());

            session.signOut();
            assertFalse(session.isSignedIn());
            assertTrue(session.accessToken().isEmpty());
            assertTrue(session.userId().isEmpty());
            assertTrue(session.email().isEmpty());
            assertEquals("Bearer session-token", logoutAuthorization.get());
            assertThrows(IllegalStateException.class, dao::findListings);

            loginStatus.set(400);
            assertThrows(IOException.class, () -> session.signIn("student@utoronto.ca", "incorrect"));
            assertFalse(session.isSignedIn());

            loginStatus.set(200);
            session.signIn("student@utoronto.ca", "correct");
            logoutStatus.set(500);
            assertThrows(IOException.class, session::signOut);
            assertFalse(session.isSignedIn());
            assertTrue(session.accessToken().isEmpty());
        }
        finally {
            server.stop(0);
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static final class MockListingsDao {
        private final SupabaseTable table;
        private final SupabaseUserSession session;

        private MockListingsDao(SupabaseTable table, SupabaseUserSession session) {
            this.table = table;
            this.session = session;
        }

        private String findListings() throws IOException {
            String token = session.accessToken()
                    .orElseThrow(() -> new IllegalStateException("Sign in first."));
            return table.select(Map.of("select", "id"), token);
        }
    }
}
