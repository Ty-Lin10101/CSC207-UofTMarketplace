package app;

import com.sun.net.httpserver.HttpServer;
import data_access.LocalListingDraftStore;
import data_access.supabase.Json;
import data_access.supabase.MarketplaceSession;
import database.SupabaseRestClient;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import use_case.create_listing.CreateListingInputData;

/** Exercises the real controllers and HTTP client without touching the team's database. */
public final class SavedListingFeaturesTest {
    public static void main(String[] args) throws Exception {
        UUID token = UUID.randomUUID();
        AtomicInteger requests = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rest/v1/rpc/", exchange -> {
            Map<?, ?> input = (Map<?, ?>) Json.parse(new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));
            String path = exchange.getRequestURI().getPath();
            int status = 200;
            String response = "";
            if (!"POST".equals(exchange.getRequestMethod()) || !token.toString().equals(input.get("p_token"))) {
                status = 403;
            } else if (path.endsWith("/toggle_my_bookmark") && "42".equals(String.valueOf(input.get("p_listing_id")))) {
                response = "true";
            } else if (path.endsWith("/my_bookmarked_listings")) {
                response = "[{\"listing_id\":42,\"title\":\"Desk\",\"price\":2.50}]";
            } else {
                status = 400;
            }
            requests.incrementAndGet();
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            SupabaseRestClient client = new SupabaseRestClient("http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-only-key");
            Path directory = Files.createTempDirectory("saved-listing-test");
            LocalListingDraftStore files = new LocalListingDraftStore(directory);
            SavedListingFeatures user = new SavedListingFeatures(new MarketplaceSession(client, "seller", token), files);
            user.bookmark.execute(42);
            check(user.bookmarkState.isBookmarked(), "Expected a successful bookmark");
            user.bookmarks.execute();
            check(user.bookmarksState.getBookmarks().get(0).getName().equals("Desk"), "Expected the saved listing");
            user.bookmark.execute(999);
            check(user.bookmarkState.getErrorMessage() != null, "Expected the server failure to be shown");

            UUID id = user.drafts.save(null, new CreateListingInputData("Desk", "", "", "", "", "", List.of()));
            user.drafts.list();
            check(user.draftsState.getDrafts().get(0).getId().equals(id), "Expected the saved draft");
            user.drafts.save(id, new CreateListingInputData("Updated desk", "", "2.", "", "", "", List.of()));
            SavedListingFeatures reopened = new SavedListingFeatures(new MarketplaceSession(client, "seller", token),
                    new LocalListingDraftStore(directory));
            reopened.drafts.list();
            check(reopened.draftsState.getDrafts().size() == 1
                    && reopened.draftsState.getDrafts().get(0).getForm().getPrice().equals("2."),
                    "Edits should survive reopening, including an unfinished price");
            SavedListingFeatures other = new SavedListingFeatures(new MarketplaceSession(client, "buyer",
                    UUID.randomUUID()), files);
            other.drafts.list();
            check(other.draftsState.getDrafts().isEmpty(), "Drafts should be private to their seller");
            other.drafts.published("seller", id);
            reopened.drafts.list();
            check(reopened.draftsState.getDrafts().size() == 1, "Another seller cannot remove the draft");
            SavedListingFeatures guest = new SavedListingFeatures(new MarketplaceSession(client, null, null), files);
            guest.bookmarks.execute();
            guest.drafts.list();
            check(guest.bookmarksState.getMessage().startsWith("Log in") && guest.draftsState.getDrafts().isEmpty(),
                    "Guests cannot read private data");
            check(requests.get() == 3, "Signed-out operations should not call the database");
            user.drafts.published("seller", id);
            user.drafts.list();
            check(user.draftsState.getDrafts().isEmpty(), "Expected successful publication cleanup");
            System.out.println("Saved listing controller and database adapter tests passed.");
        } finally {
            server.stop(0);
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
