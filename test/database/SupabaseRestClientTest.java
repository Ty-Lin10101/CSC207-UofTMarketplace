package database;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Lightweight local HTTP smoke tests for the dependency-free Supabase client. */
public final class SupabaseRestClientTest {
    private SupabaseRestClientTest() {
    }

    public static void main(String[] args) throws Exception {
        final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final AtomicReference<String> requestBody = new AtomicReference<>();
        final AtomicReference<String> apiKey = new AtomicReference<>();
        final AtomicReference<String> authorization = new AtomicReference<>();
        final AtomicReference<String> requestMethod = new AtomicReference<>();
        final AtomicReference<String> rawQuery = new AtomicReference<>();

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
            apiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, "[]");
        });
        server.createContext("/rest/v1/rpc/fails", exchange -> respond(exchange, 403, "{\"message\":\"denied\"}"));
        server.start();
        try {
            final String url = "http://127.0.0.1:" + server.getAddress().getPort();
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

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body)
            throws IOException {
        final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void check(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
