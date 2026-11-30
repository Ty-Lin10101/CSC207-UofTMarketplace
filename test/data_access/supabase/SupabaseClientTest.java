package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SupabaseClientTest {
    @Test
    void publishableKeyGoesInTheApiKeyHeaderOnly() throws IOException {
        final FakeSupabase fake = new FakeSupabase();
        fake.answer("GET /rest/v1/listings", 200, "[]");
        assertEquals(List.of(), fake.client("sb_publishable_abc").select("listings", "select=id"));
        final FakeSupabase.Sent request = fake.last("GET /rest/v1/listings?select=id");
        assertEquals("sb_publishable_abc", request.headers.get("apikey"));
        assertFalse(request.headers.containsKey("Authorization"));
        assertNull(request.body);
    }

    @Test
    void legacyAnonKeyIsAlsoSentAsBearerToken() throws IOException {
        final FakeSupabase fake = new FakeSupabase();
        fake.answer("POST /rest/v1/rpc/log_out", 204, "");
        assertNull(fake.client("eyJhbGciOi.test").rpc("log_out", Map.of("p_token", "t")));
        final FakeSupabase.Sent request = fake.last("POST /rest/v1/rpc/log_out");
        assertEquals("Bearer eyJhbGciOi.test", request.headers.get("Authorization"));
        assertEquals("application/json", request.headers.get("Content-Type"));
        assertEquals("t", request.json().get("p_token"));
    }

    @Test
    void errorsCarrySupabasesMessage() {
        final FakeSupabase fake = new FakeSupabase();
        fake.answer("POST /rest/v1/rpc/sign_up", 409,
                "{\"code\":\"23505\",\"message\":\"Username is already taken.\"}");
        fake.answer("GET /rest/v1/listings", 401, "{\"message\":\"Invalid API key\"}");
        fake.answer("GET /rest/v1/users", 500, "<html>oops</html>");
        final SupabaseClient client = fake.client("key");
        final SupabaseClient.SupabaseException taken = assertThrows(SupabaseClient.SupabaseException.class,
                () -> client.rpc("sign_up", Map.of()));
        assertEquals("Username is already taken.", taken.getMessage());
        assertEquals(409, taken.getStatus());
        assertTrue(taken.isRejection());
        final SupabaseClient.SupabaseException badKey = assertThrows(SupabaseClient.SupabaseException.class,
                () -> client.select("listings", "select=id"));
        assertFalse(badKey.isRejection());
        final SupabaseClient.SupabaseException server = assertThrows(SupabaseClient.SupabaseException.class,
                () -> client.select("users", "select=username"));
        assertEquals("<html>oops</html>", server.getMessage());
        assertFalse(server.isRejection());
    }

    @Test
    void nonJsonSuccessIsAnError() {
        final FakeSupabase fake = new FakeSupabase();
        fake.answer("GET /rest/v1/listings", 200, "not json");
        assertThrows(IOException.class, () -> fake.client("key").select("listings", ""));
    }

    @Test
    void uploadsReturnThePublicUrl() throws IOException {
        final FakeSupabase fake = new FakeSupabase();
        fake.answer("POST /storage/v1/object/listing-photos/", 200, "{\"Key\":\"listing-photos/listings/a.png\"}");
        final String url = fake.client("key").upload("listing-photos", "listings/a.png", new byte[] {1, 2},
                "image/png");
        assertEquals(FakeSupabase.URL + "/storage/v1/object/public/listing-photos/listings/a.png", url);
        assertEquals("image/png", fake.last("POST /storage").headers.get("Content-Type"));
    }

    @Test
    void urlAndKeyAreRequiredAndValuesAreEncoded() {
        assertThrows(IllegalArgumentException.class, () -> new SupabaseClient(" ", "key", new FakeSupabase()));
        assertThrows(IllegalArgumentException.class,
            () -> new SupabaseClient("https://x.co", null, new FakeSupabase()));
        assertEquals("red%20chair%26x%3D1", SupabaseClient.encode("red chair&x=1"));
    }
}
