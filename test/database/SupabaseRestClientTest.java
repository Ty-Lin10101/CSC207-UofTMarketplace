package database;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Lightweight local HTTP smoke tests for the dependency-free Supabase client. */
public final class SupabaseRestClientTest {
    private SupabaseRestClientTest() {
    }

    public static void main(String[] args) throws Exception {
        testDotEnvParsing();

        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final AtomicReference<String> requestBody = new AtomicReference<>();
        final AtomicReference<String> apiKey = new AtomicReference<>();
        final AtomicReference<String> authorization = new AtomicReference<>();
        final AtomicReference<String> requestMethod = new AtomicReference<>();
        final AtomicReference<String> rawQuery = new AtomicReference<>();
        final AtomicReference<String> prefer = new AtomicReference<>();

        server.createContext("/rest/v1/rpc/search_listings", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            apiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, "{\"ok\":true}");
        });
        server.createContext("/rest/v1/listings", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            rawQuery.set(exchange.getRequestURI().getRawQuery());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            apiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            prefer.set(exchange.getRequestHeaders().getFirst("Prefer"));
            respond(exchange, 200, "[]");
        });
        server.createContext("/rest/v1/rpc/fails", exchange -> respond(exchange, 403, "{\"message\":\"denied\"}"));
        server.start();
        try {
            final String url = "http://127.0.0.1:" + server.getAddress().getPort();
            testDotEnvConfiguration(url, apiKey);
            final SupabaseRestClient client = new SupabaseRestClient(url, "sb_publishable_test");
            final String rpcResponse = client.rpc("search_listings",
                    Map.of("p_keyword", "red \"chair\"\n"), "user-token");
            check("{\"ok\":true}".equals(rpcResponse), "RPC response body was not returned");
            check("POST".equals(requestMethod.get()), "RPC must use POST");
            check("{\"p_keyword\":\"red \\\"chair\\\"\\n\"}".equals(requestBody.get()),
                    "RPC JSON argument wasn't escaped correctly: " + requestBody.get());
            check("sb_publishable_test".equals(apiKey.get()), "Publishable key header is missing");
            check("Bearer user-token".equals(authorization.get()), "User access token header is missing");

            client.select("listings", Map.of("select", "id,title", "status", "eq.Active"), null);
            check("GET".equals(requestMethod.get()), "Table read must use GET");
            check(rawQuery.get().contains("select=id%2Ctitle") && rawQuery.get().contains("status=eq.Active"),
                    "PostgREST query parameters weren't encoded correctly: " + rawQuery.get());
            check(authorization.get() == null, "Anonymous requests must not send a user token");

            final SupabaseTable listings = new SupabaseTable(client, "listings");
            final String insertResponse = listings.insert(
                    Map.of("title", "Desk", "price", 25), "user-token");
            check("[]".equals(insertResponse), "Insert response body should be returned");
            check("POST".equals(requestMethod.get()), "Insert must use POST");
            check(requestBody.get().contains("\"title\":\"Desk\"")
                            && requestBody.get().contains("\"price\":25"),
                    "Insert JSON body was incorrect: " + requestBody.get());
            check("return=representation".equals(prefer.get()), "Insert should request returned rows");
            check("Bearer user-token".equals(authorization.get()), "Insert should use the provided access token");

            listings.update(Map.of("price", 20), Map.of("id", "eq.42"), null);
            check("PATCH".equals(requestMethod.get()), "Update must use PATCH");
            check("{\"price\":20}".equals(requestBody.get()), "Update JSON body was incorrect");
            check(rawQuery.get().contains("id=eq.42"), "Update filter was missing: " + rawQuery.get());
            check("return=representation".equals(prefer.get()), "Update should request returned rows");

            listings.delete(Map.of("id", "eq.42"), null);
            check("DELETE".equals(requestMethod.get()), "Delete must use DELETE");
            check(rawQuery.get().contains("id=eq.42"), "Delete filter was missing: " + rawQuery.get());
            check("return=representation".equals(prefer.get()), "Delete should request returned rows");

            expectIllegalArgument(() -> client.update("listings", Map.of("price", 1), Map.of(), null),
                    "Update without filters must be rejected");
            expectIllegalArgument(() -> client.delete("listings", Map.of(), null),
                    "Delete without filters must be rejected");

            try {
                client.rpc("fails", Map.of(), null);
                throw new AssertionError("Non-success HTTP response should fail");
            }
            catch (IOException expected) {
                check(expected.getMessage().contains("HTTP 403"), "HTTP status should be included in the error");
            }

            System.out.println("Supabase REST client smoke tests passed.");
        }
        finally {
            server.stop(0);
        }
    }

    private static void testDotEnvParsing() throws IOException {
        final Path envFile = Files.createTempFile("supabase-test", ".env");
        try {
            Files.writeString(envFile,
                    "# local configuration\n"
                            + "SUPABASE_URL=https://example.supabase.co # project URL\n"
                            + "export SUPABASE_KEY='sb_publishable_test'\n"
                            + "OTHER_SETTING=ignored\n",
                    StandardCharsets.UTF_8);
            final Map<String, String> values = SupabaseRestClient.readDotEnv(envFile);
            check("https://example.supabase.co".equals(values.get("SUPABASE_URL")),
                    ".env URL parsing failed");
            check("sb_publishable_test".equals(values.get("SUPABASE_KEY")),
                    ".env key parsing failed");
            check(values.size() == 2, "Unrelated .env settings should be ignored");
        }
        finally {
            Files.deleteIfExists(envFile);
        }
    }

    private static void testDotEnvConfiguration(String localUrl, AtomicReference<String> receivedApiKey)
            throws IOException {
        final Path envFile = Files.createTempFile("supabase-config-test", ".env");
        try {
            Files.writeString(envFile,
                    "SUPABASE_URL=" + localUrl + "\n"
                            + "SUPABASE_KEY=sb_publishable_from_file\n",
                    StandardCharsets.UTF_8);
            final SupabaseRestClient fileConfiguredClient =
                    SupabaseRestClient.fromEnvironment(Map.of(), envFile);
            fileConfiguredClient.select("listings", Map.of("select", "id", "limit", "0"), null);
            check("sb_publishable_from_file".equals(receivedApiKey.get()),
                    ".env credentials were not used to configure the client");

            final SupabaseRestClient envOverridesFileClient = SupabaseRestClient.fromEnvironment(
                    Map.of("SUPABASE_URL", localUrl, "SUPABASE_KEY", "sb_publishable_from_environment"), envFile);
            envOverridesFileClient.select("listings", Map.of("select", "id", "limit", "0"), null);
            check("sb_publishable_from_environment".equals(receivedApiKey.get()),
                    "Environment variables must take precedence over .env values");
        }
        finally {
            Files.deleteIfExists(envFile);
        }
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body)
            throws IOException {
        final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void expectIllegalArgument(TestAction action, String message) throws Exception {
        try {
            action.run();
        }
        catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface TestAction {
        void run() throws Exception;
    }

    private static void check(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
