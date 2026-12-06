package data_access.supabase;

import Entities.User;
import Entities.UserBuilder;
import com.sun.net.httpserver.HttpServer;
import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.LocalImageUploadGateway;
import data_access.LocalListingDraftStore;
import database.SupabaseRestClient;
import database.SupabaseTableOperations;
import interface_adapter.listing_drafts.ListingDraftController;
import interface_adapter.listing_drafts.ListingDraftPresenter;
import interface_adapter.listing_drafts.ListingDraftViewModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.create_listing.CreateListingInputData;
import use_case.listing_drafts.ListingDraft;
import use_case.listing_drafts.ListingDraftInteractor;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SupabaseListingDraftStoreTest {
    private static final String SELLER_ID = "daf2b564-2e82-4511-b505-2c6d652c7fdf";
    private static final String OTHER_ID = "70d7a5e6-a498-41aa-b922-d50f21384a69";
    private static final MarketplaceSession SELLER = new MarketplaceSession(SELLER_ID, "seller", "seller-token");
    private static final MarketplaceSession OTHER = new MarketplaceSession(OTHER_ID, "other", "other-token");

    @TempDir
    Path directory;

    @Test
    void syncsFormFieldsAndRetainsPrivateAttachmentsOnlyOnThisDevice() throws IOException {
        DraftTable server = new DraftTable();
        LocalListingDraftStore files = new LocalListingDraftStore(directory.resolve("device"));
        SupabaseListingDraftStore store = store(server, SELLER, files);
        String privatePath = directory.resolve("personal-photo.jpg").toString();
        UUID id = store.save("seller", new ListingDraft(UUID.randomUUID(),
                form("", "not entered yet", List.of(privatePath))));

        Map<String, Object> row = server.records.get(1);
        assertEquals(SELLER_ID, row.get("seller_id"));
        assertEquals("Draft", row.get("status"));
        assertEquals("St. George", row.get("campus"));
        assertEquals(List.of("Furniture"), row.get("categories"));
        assertEquals("NaN", row.get("price"));
        assertFalse(Json.write(row).contains("personal-photo.jpg"));

        ListingDraft reopened = store(server, SELLER, files).list("seller").get(0);
        assertEquals(id, reopened.getId());
        assertEquals("Untitled listing", reopened.toString());
        assertEquals("not entered yet", reopened.getForm().getPrice());
        assertEquals(List.of(privatePath), reopened.getForm().getImagePaths());

        SupabaseListingDraftStore secondDevice = store(server, SELLER,
                new LocalListingDraftStore(directory.resolve("another-device")));
        ListingDraft synced = secondDevice.list("seller").get(0);
        assertEquals(id, synced.getId());
        assertEquals("", synced.getForm().getPrice());
        assertTrue(synced.getForm().getImagePaths().isEmpty());

        assertEquals(id, secondDevice.save("seller", new ListingDraft(id, form("Free chair", "0", List.of()))));
        assertEquals(1, server.records.size());
        assertEquals(BigDecimal.ZERO, server.records.get(1).get("price"));
        assertEquals("0", store.list("seller").get(0).getForm().getPrice());
    }

    @Test
    void keepsDraftReadsEditsAndDeletesScopedToTheSignedInSeller() throws IOException {
        DraftTable server = new DraftTable();
        LocalListingDraftStore files = new LocalListingDraftStore(directory);
        AtomicReference<MarketplaceSession> session = new AtomicReference<>(SELLER);
        SupabaseListingDraftStore store = new SupabaseListingDraftStore(server, session::get, () -> null, files);
        UUID id = store.save("seller", new ListingDraft(UUID.randomUUID(), form("Desk", "20", List.of())));

        session.set(OTHER);
        assertTrue(store.list("other").isEmpty());
        assertThrows(IOException.class, () -> store.list("seller"));
        assertThrows(IOException.class, () -> store.save("other", new ListingDraft(id, form("Other", "1", List.of()))));
        store.remove("other", id);
        assertEquals("Desk", server.records.get(1).get("name"));

        session.set(null);
        assertThrows(IOException.class, () -> store.remove("seller", id));

        session.set(SELLER);
        store.remove("seller", id);
        store.remove("seller", id);
        assertTrue(store.list("seller").isEmpty());
    }

    @Test
    void uploadsTheFormWhenAnOlderLocalDraftIsResaved() throws IOException {
        DraftTable server = new DraftTable();
        LocalListingDraftStore files = new LocalListingDraftStore(directory);
        SupabaseListingDraftStore store = store(server, SELLER, files);
        UUID localId = UUID.randomUUID();
        files.save("seller", new ListingDraft(localId, form("Before", "", List.of())));

        assertEquals(localId, store.list("seller").get(0).getId());
        UUID cloudId = store.save("seller", new ListingDraft(localId, form("After", "25.50", List.of())));
        assertNotEquals(localId, cloudId);
        assertTrue(files.list("seller").isEmpty());
        assertEquals(cloudId, store.list("seller").get(0).getId());
        assertEquals("After", store.list("seller").get(0).getForm().getTitle());
    }

    @Test
    void retryAfterPublicationCleansUpTheSupabaseDraftWithoutPublishingAgain() throws IOException {
        DraftTable server = new DraftTable();
        SupabaseListingDraftStore store = store(server, SELLER, new LocalListingDraftStore(directory));
        ListingDraftViewModel model = new ListingDraftViewModel();
        ListingDraftController controller = new ListingDraftController(
                new ListingDraftInteractor(store, SELLER, new ListingDraftPresenter(model)));
        User seller = new UserBuilder().username("seller").campus("St. George").build();
        InMemoryMarketplaceDataAccessObject listings = new InMemoryMarketplaceDataAccessObject(seller);
        LocalImageUploadGateway images = new LocalImageUploadGateway(directory.resolve("images"));
        UUID id = controller.save(null, form("Desk", "", List.of()));

        controller.publish(id, listings, images);
        assertTrue(seller.getListings().isEmpty());
        assertEquals(1, store.list("seller").size());

        assertEquals(id, controller.save(id, form("Desk", "25", List.of())));
        server.blockDelete = true;
        controller.publish(id, listings, images);
        assertEquals(1, seller.getListings().size());
        assertEquals(1, store.list("seller").size());
        assertTrue(model.getMessage().contains("needs to be removed"));

        server.blockDelete = false;
        controller.publish(id, listings, images);
        assertEquals(1, seller.getListings().size());
        assertTrue(store.list("seller").isEmpty());
    }

    @Test
    void acceptsTheHighestDraftPriceAndKeepsTheSavedRowWhenAnEditExceedsIt() {
        DraftTable server = new DraftTable();
        SupabaseListingDraftStore store = store(server, SELLER, new LocalListingDraftStore(directory));
        ListingDraftViewModel model = new ListingDraftViewModel();
        ListingDraftController controller = new ListingDraftController(
                new ListingDraftInteractor(store, SELLER, new ListingDraftPresenter(model)));

        UUID id = controller.save(null, form("Desk", "99999999.99", List.of()));
        assertEquals(new UUID(0, 1), id);
        assertEquals("Draft", server.records.get(1).get("status"));
        assertNull(controller.save(id, form("Desk edit", "100000000", List.of())));
        assertTrue(model.getMessage().contains("$99,999,999.99 or less"));
        assertEquals("Desk", server.records.get(1).get("name"));
        assertEquals(new BigDecimal("99999999.99"), server.records.get(1).get("price"));
    }

    @Test
    void explainsSupabaseSaveErrorsWithoutExposingTheResponseBody() throws IOException {
        AtomicInteger status = new AtomicInteger(400);
        AtomicReference<String> code = new AtomicReference<>("22003");
        AtomicReference<String> message = new AtomicReference<>("");
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rest/v1/listing_drafts", exchange -> {
            byte[] response = Json.write(Map.of("code", code.get(), "message", message.get(),
                            "details", "Raw database error details"))
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            SupabaseRestClient rest = new SupabaseRestClient("http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-key");
            SupabaseListingDraftStore store = store(rest, SELLER, new LocalListingDraftStore(directory));
            ListingDraftViewModel model = new ListingDraftViewModel();
            ListingDraftController controller = new ListingDraftController(
                    new ListingDraftInteractor(store, SELLER, new ListingDraftPresenter(model)));

            assertNull(controller.save(null, form("Desk", "25.50", List.of())));
            assertTrue(model.getMessage().contains("price is too large"));
            assertTrue(model.getMessage().contains("Your edits are still here"));

            code.set("23514");
            message.set("new row for relation \"listing_drafts\" violates check constraint "
                    + "\"listing_drafts_status_check\"");
            assertNull(controller.save(null, form("Desk", "67", List.of())));
            assertTrue(model.getMessage().contains("listing_drafts_status_check"));
            assertFalse(model.getMessage().contains("Raw database error details"));

            code.set("42501");
            status.set(403);
            assertNull(controller.save(null, form("Desk", "25.50", List.of())));
            assertTrue(model.getMessage().contains("denied permission"));
            assertFalse(model.getMessage().contains("Raw database error details"));

            code.set("PGRST000");
            status.set(503);
            assertNull(controller.save(null, form("Desk", "25.50", List.of())));
            assertTrue(model.getMessage().contains("Check Drafts before retrying"));
        } finally {
            server.stop(0);
        }
    }

    private static SupabaseListingDraftStore store(SupabaseTableOperations tables, MarketplaceSession session,
                                                    LocalListingDraftStore local) {
        return new SupabaseListingDraftStore(tables, () -> session, () -> "St. George", local);
    }

    private static CreateListingInputData form(String name, String price, List<String> photos) {
        return new CreateListingInputData(name, "A draft description", price, "Furniture", "Good", photos);
    }

    private static final class DraftTable implements SupabaseTableOperations {
        private final Map<Integer, Map<String, Object>> records = new LinkedHashMap<>();
        private int nextId = 1;
        private boolean blockDelete;

        @Override
        public String select(String table, Map<String, String> query, String token) {
            String owner = checkScope(table, query, token);
            String idFilter = query.get("id");
            List<Map<String, Object>> selection = new ArrayList<>();
            for (Map.Entry<Integer, Map<String, Object>> row : records.entrySet()) {
                if (owner.equals(row.getValue().get("seller_id")) && matchesId(row.getKey(), idFilter)) {
                    selection.add(row.getValue());
                }
            }
            return Json.write(selection);
        }

        @Override
        public String insert(String table, Map<String, ?> values, String token) {
            assertEquals("listing_drafts", table);
            assertEquals(owner(token), values.get("seller_id"));
            assertEquals("Draft", values.get("status"));
            Map<String, Object> row = new HashMap<>(values);
            int id = nextId++;
            row.put("id", id);
            records.put(id, row);
            return Json.write(List.of(row));
        }

        @Override
        public String update(String table, Map<String, ?> values, Map<String, String> filters, String token) {
            Map<String, Object> row = matchingRow(table, filters, token);
            if (row == null) {
                return "[]";
            }
            assertFalse(values.containsKey("seller_id"));
            row.putAll(values);
            return Json.write(List.of(row));
        }

        @Override
        public String delete(String table, Map<String, String> filters, String token) {
            Map<String, Object> row = matchingRow(table, filters, token);
            if (row == null || blockDelete) {
                return "[]";
            }
            records.remove(row.get("id"));
            return Json.write(List.of(row));
        }

        private Map<String, Object> matchingRow(String table, Map<String, String> filters, String token) {
            String owner = checkScope(table, filters, token);
            String idFilter = filters.get("id");
            assertTrue(idFilter.startsWith("eq."));
            Map<String, Object> row = records.get(Integer.valueOf(idFilter.substring(3)));
            return row != null && owner.equals(row.get("seller_id")) ? row : null;
        }

        private static String checkScope(String table, Map<String, String> filters, String token) {
            assertEquals("listing_drafts", table);
            String owner = owner(token);
            assertEquals("eq." + owner, filters.get("seller_id"));
            return owner;
        }

        private static String owner(String token) {
            return Map.of("seller-token", SELLER_ID, "other-token", OTHER_ID).get(token);
        }

        private static boolean matchesId(int id, String filter) {
            return filter == null || ("eq." + id).equals(filter)
                    || filter.startsWith("gt.") && id > Integer.parseInt(filter.substring(3));
        }
    }
}
