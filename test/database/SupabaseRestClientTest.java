package database;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SupabaseRestClientTest {
    @Test
    void sendsRestRequestsAndLoadsEnvironmentConfiguration() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> requestBody = new AtomicReference<>();
        AtomicReference<String> apiKey = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> requestMethod = new AtomicReference<>();
        AtomicReference<String> rawQuery = new AtomicReference<>();
        AtomicReference<String> prefer = new AtomicReference<>();

        server.createContext("/rest/v1/rpc/search_listings", exchange -> {
            capture(exchange, requestMethod, requestBody, apiKey, authorization, null, null);
            respond(exchange, 200, "{\"ok\":true}");
        });
        server.createContext("/rest/v1/listings", exchange -> {
            capture(exchange, requestMethod, requestBody, apiKey, authorization, rawQuery, prefer);
            respond(exchange, 200, "[]");
        });
        server.createContext("/rest/v1/rpc/fails",
                exchange -> respond(exchange, 403, "{\"message\":\"denied\"}"));
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            Path envFile = Files.createTempFile("supabase-config-test", ".env");
            try {
                Files.writeString(envFile, "SUPABASE_URL=" + url + "\n"
                        + "SUPABASE_KEY=sb_publishable_from_file\n", StandardCharsets.UTF_8);
                SupabaseRestClient fileClient = SupabaseRestClient.fromEnvironment(Map.of(), envFile);
                fileClient.select("listings", Map.of("select", "id", "limit", "0"), null);
                assertEquals("sb_publishable_from_file", apiKey.get());

                SupabaseRestClient envClient = SupabaseRestClient.fromEnvironment(
                        Map.of("SUPABASE_URL", url, "SUPABASE_KEY", "sb_publishable_from_environment"), envFile);
                envClient.select("listings", Map.of("select", "id", "limit", "0"), null);
                assertEquals("sb_publishable_from_environment", apiKey.get());
            }
            finally {
                Files.deleteIfExists(envFile);
            }

            SupabaseRestClient client = new SupabaseRestClient(url, "sb_publishable_test");
            assertEquals("{\"ok\":true}", client.rpc("search_listings",
                    Map.of("p_keyword", "red \"chair\"\n"), "user-token"));
            assertEquals("POST", requestMethod.get());
            assertEquals("{\"p_keyword\":\"red \\\"chair\\\"\\n\"}", requestBody.get());
            assertEquals("sb_publishable_test", apiKey.get());
            assertEquals("Bearer user-token", authorization.get());

            client.select("listings", Map.of("select", "id,title", "campus", "eq.Scarborough"), null);
            assertEquals("GET", requestMethod.get());
            assertTrue(rawQuery.get().contains("select=id%2Ctitle"));
            assertTrue(rawQuery.get().contains("campus=eq.Scarborough"));
            assertNull(authorization.get());

            SupabaseTable listings = new SupabaseTable(client, "listings");
            assertEquals("[]", listings.insert(Map.of("title", "Desk", "price", 25), "user-token"));
            assertEquals("POST", requestMethod.get());
            assertTrue(requestBody.get().contains("\"title\":\"Desk\""));
            assertTrue(requestBody.get().contains("\"price\":25"));
            assertEquals("return=representation", prefer.get());
            assertEquals("Bearer user-token", authorization.get());

            listings.update(Map.of("price", 20), Map.of("id", "eq.42"), null);
            assertEquals("PATCH", requestMethod.get());
            assertEquals("{\"price\":20}", requestBody.get());
            assertTrue(rawQuery.get().contains("id=eq.42"));
            assertEquals("return=representation", prefer.get());

            listings.delete(Map.of("id", "eq.42"), null);
            assertEquals("DELETE", requestMethod.get());
            assertTrue(rawQuery.get().contains("id=eq.42"));
            assertEquals("return=representation", prefer.get());

            assertThrows(IllegalArgumentException.class,
                    () -> client.update("listings", Map.of("price", 1), Map.of(), null));
            assertThrows(IllegalArgumentException.class, () -> client.delete("listings", Map.of(), null));
            IOException exception = assertThrows(IOException.class, () -> client.rpc("fails", Map.of(), null));
            assertTrue(exception.getMessage().contains("HTTP 403"));
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void parsesDotEnvValuesAndIgnoresUnrelatedEntries() throws IOException {
        Path envFile = Files.createTempFile("supabase-test", ".env");
        try {
            Files.writeString(envFile, "# local configuration\n"
                    + "SUPABASE_URL=https://example.supabase.co # project URL\n"
                    + "export SUPABASE_KEY='sb_publishable_test'\n"
                    + "OTHER_SETTING=ignored\n", StandardCharsets.UTF_8);
            Map<String, String> values = SupabaseRestClient.readDotEnv(envFile);
            assertEquals("https://example.supabase.co", values.get("SUPABASE_URL"));
            assertEquals("sb_publishable_test", values.get("SUPABASE_KEY"));
            assertEquals(2, values.size());
        }
        finally {
            Files.deleteIfExists(envFile);
        }
    }

    private static void capture(HttpExchange exchange, AtomicReference<String> method,
                                AtomicReference<String> body, AtomicReference<String> apiKey,
                                AtomicReference<String> authorization, AtomicReference<String> query,
                                AtomicReference<String> prefer) throws IOException {
        method.set(exchange.getRequestMethod());
        body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        apiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
        authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
        if (query != null) {
            query.set(exchange.getRequestURI().getRawQuery());
        }
        if (prefer != null) {
            prefer.set(exchange.getRequestHeaders().getFirst("Prefer"));
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
