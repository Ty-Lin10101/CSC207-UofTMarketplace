package database;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Local mock-server tests for the Supabase session and table request flow. */
public final class SupabaseUserSessionTest {
    private SupabaseUserSessionTest() {
    }

    public static void main(String[] args) throws Exception {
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
            check(!session.isSignedIn() && session.accessToken().isEmpty()
                            && session.userId().isEmpty() && session.email().isEmpty(),
                    "Sign-out should clear the local session.");
            check("Bearer session-token".equals(logoutAuthorization.get()),
                    "Sign-out request did not include the session bearer token.");
            expectSignedOut(dao);

            loginStatus.set(400);
            expectIOException(() -> session.signIn("student@utoronto.ca", "incorrect"));
            check(!session.isSignedIn(), "Rejected sign-in should not establish a session.");

            loginStatus.set(200);
            session.signIn("student@utoronto.ca", "correct");
            logoutStatus.set(500);
            expectIOException(session::signOut);
            check(!session.isSignedIn() && session.accessToken().isEmpty(),
                    "Local session should be cleared even when remote logout fails.");

            System.out.println("Supabase user session mock tests passed.");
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

    private static void expectSignedOut(MockListingsDao dao) throws Exception {
        try {
            dao.findListings();
        }
        catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("A protected DAO operation should fail after sign-out.");
    }

    private static void expectIOException(TestAction action) throws Exception {
        try {
            action.run();
        }
        catch (IOException expected) {
            return;
        }
        throw new AssertionError("Expected the failed Auth request to raise IOException.");
    }

    private static void check(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }

    @FunctionalInterface
    private interface TestAction {
        void run() throws Exception;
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
