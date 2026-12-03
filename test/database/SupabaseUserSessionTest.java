package database;

import data_access.LoginDataAccessObject;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SupabaseUserSessionTest {
    @Test
    void managesSignInSignOutAndProtectedDaoRequests() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> authRequestBody = new AtomicReference<>();
        AtomicReference<String> signupRequestBody = new AtomicReference<>();
        AtomicReference<String> authApiKey = new AtomicReference<>();
        AtomicReference<String> restAuthorization = new AtomicReference<>();
        AtomicReference<String> restApiKey = new AtomicReference<>();
        AtomicReference<String> logoutAuthorization = new AtomicReference<>();
        AtomicReference<Integer> loginStatus = new AtomicReference<>(200);
        AtomicReference<Integer> logoutStatus = new AtomicReference<>(204);
        AtomicReference<String> signupResponse = new AtomicReference<>(
                "{\"access_token\":\"signup-token\",\"user\":{\"id\":\"new-user\",\"email\":\"new@utoronto.ca\"}}");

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
        server.createContext("/auth/v1/signup", exchange -> {
            signupRequestBody.set(readBody(exchange));
            respond(exchange, 200, signupResponse.get());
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

            session.signUp(" new@utoronto.ca ", "Strong\"Pass1!",
                    Map.of("username", "new_user", "first_name", "New", "bio", "Buyer"));
            assertTrue(session.isSignedIn());
            assertEquals("signup-token", session.accessToken().orElseThrow());
            assertEquals("new-user", session.userId().orElseThrow());
            assertEquals("new@utoronto.ca", session.email().orElseThrow());
            assertTrue(signupRequestBody.get().contains("\"email\":\"new@utoronto.ca\""));
            assertTrue(signupRequestBody.get().contains("\"password\":\"Strong\\\"Pass1!\""));
            assertTrue(signupRequestBody.get().contains("\"data\":{"));
            assertTrue(signupRequestBody.get().contains("\"username\":\"new_user\""));
            assertTrue(signupRequestBody.get().contains("\"first_name\":\"New\""));
            assertTrue(signupRequestBody.get().contains("\"bio\":\"Buyer\""));
            session.signOut();

            signupResponse.set("{\"user\":{\"id\":\"pending-user\",\"email\":\"pending@utoronto.ca\"}}");
            IOException confirmationRequired = assertThrows(IOException.class,
                    () -> session.signUp("pending@utoronto.ca", "StrongPass1!"));
            assertTrue(confirmationRequired.getMessage().contains("email confirmation is enabled"));
            assertFalse(session.isSignedIn());

            session.signIn(" student@utoronto.ca ", "pass\"word");
            check(session.isSignedIn(), "Successful sign-in should establish a session.");
            check("session-token".equals(session.accessToken().orElse(null)),
                    "Access token was not retained.");
            check("user-123".equals(session.userId().orElse(null)),
                    "Nested Supabase Auth user ID was not read.");
            check("student@utoronto.ca".equals(session.email().orElse(null)),
                    "Authenticated email was not read.");
            check(authRequestBody.get().contains("\"email\":\"student@utoronto.ca\"")
                            && authRequestBody.get().contains("\"password\":\"pass\\\"word\""),
                    "Sign-in request JSON was not correctly normalized or escaped.");
            check("test-publishable-key".equals(authApiKey.get()),
                    "Auth request did not include the publishable key.");

            SupabaseRestClient restClient = new SupabaseRestClient(projectUrl, "test-publishable-key");
            SupabaseTable listings = new SupabaseTable(restClient, "listings");
            MockListingsDao dao = new MockListingsDao(listings, session);
            check("[{\"id\":42}]".equals(dao.findListings()),
                    "DAO did not return the mock PostgREST response.");
            check("Bearer session-token".equals(restAuthorization.get()),
                    "Session token was not forwarded through the DAO, table, and REST client.");
            check("test-publishable-key".equals(restApiKey.get()),
                    "PostgREST request did not include the publishable key.");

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
            LoginDataAccessObject loginDataAccess =
                    new LoginDataAccessObject(new SupabaseRestClient(projectUrl, "test-publishable-key"), session);
            assertNull(loginDataAccess.authenticate("student@utoronto.ca", "incorrect"));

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

    private static void check(boolean condition, String message) {
        assertTrue(condition, message);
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
