package app;

import Entities.Listing;
import Entities.User;
import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.LocalImageUploadGateway;
import data_access.LocalListingDraftStore;
import data_access.supabase.MarketplaceSession;
import database.SupabaseTableOperations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import use_case.create_listing.CreateListingDataAccessInterface;
import use_case.create_listing.CreateListingInputData;
import use_case.view_bookmarks.BookmarkedListingData;

/** Runs the controllers against a test implementation of Tyler's table interface. */
public final class SavedListingFeaturesTest {
    public static void main(String[] args) throws Exception {
        TestTables tables = new TestTables();
        MarketplaceSession seller = new MarketplaceSession("profile-a", "seller", "token-a");
        MarketplaceSession buyer = new MarketplaceSession("profile-b", "buyer", "token-b");
        Path directory = Files.createTempDirectory("saved-listing-test");
        LocalListingDraftStore files = new LocalListingDraftStore(directory);
        SavedListingFeatures user = new SavedListingFeatures(tables, seller, files);
        user.bookmark.execute(42);
        check(user.bookmarkState.isBookmarked(), "Expected a successful bookmark");
        user.bookmarks.execute();
        BookmarkedListingData item = user.bookmarksState.getBookmarks().get(0);
        check(item.getListingId() == 42 && item.getName().equals("Desk") && item.getPrice() == 2.5,
                "Expected the joined listing's ID, name and price");
        SavedListingFeatures buyerFeatures = new SavedListingFeatures(tables, buyer, files);
        buyerFeatures.bookmarks.execute();
        check(buyerFeatures.bookmarksState.getBookmarks().isEmpty(), "Bookmarks belong to one account");
        user.bookmark.execute(42);
        user.bookmarks.execute();
        check(!user.bookmarkState.isBookmarked() && user.bookmarksState.getBookmarks().isEmpty(),
                "Removing the bookmark should update both use cases");
        user.bookmark.execute(999);
        check(user.bookmarkState.getErrorMessage() != null, "Expected a missing listing message");

        UUID id = user.drafts.save(null, new CreateListingInputData("Desk", "", "", "", "", "", List.of()));
        user.drafts.list();
        check(user.draftsState.getDrafts().get(0).getId().equals(id), "Expected the saved draft");
        user.drafts.save(id, new CreateListingInputData("Updated desk", "", "2.", "", "", "", List.of()));
        SavedListingFeatures reopened = new SavedListingFeatures(tables, seller,
                new LocalListingDraftStore(directory));
        reopened.drafts.list();
        check(reopened.draftsState.getDrafts().size() == 1
                && reopened.draftsState.getDrafts().get(0).getForm().getPrice().equals("2."),
                "Edits should survive reopening, including an unfinished price");
        buyerFeatures.drafts.list();
        check(buyerFeatures.draftsState.getDrafts().isEmpty(), "Drafts should be private to their seller");
        buyerFeatures.drafts.published("seller", id);
        reopened.drafts.list();
        check(reopened.draftsState.getDrafts().size() == 1, "Another seller cannot remove the draft");
        SavedListingFeatures guest = new SavedListingFeatures(tables, new MarketplaceSession(null, null, null), files);
        int beforeGuest = tables.requests;
        guest.bookmarks.execute();
        guest.drafts.list();
        check(guest.bookmarksState.getMessage().startsWith("Log in") && guest.draftsState.getDrafts().isEmpty(),
                "Guests cannot read private data");
        check(tables.requests == beforeGuest, "Signed-out operations should not call the database");
        User sellerAccount = new User();
        sellerAccount.setUsername("seller");
        InMemoryMarketplaceDataAccessObject listings = new InMemoryMarketplaceDataAccessObject(sellerAccount);
        LocalImageUploadGateway images = new LocalImageUploadGateway(directory.resolve("images"));
        reopened.drafts.publish(id, listings, images);
        check("Enter a description.".equals(reopened.draftsState.getMessage())
                        && reopened.draftsState.getDrafts().size() == 1 && sellerAccount.getListings().isEmpty(),
                "An incomplete draft should remain available with UC5's validation message");

        CreateListingInputData complete = new CreateListingInputData(
                "Desk", "Wooden desk", "25.50", "Furniture", "Used", "St. George", List.of());
        reopened.drafts.save(id, complete);
        User otherAccount = new User();
        otherAccount.setUsername("buyer");
        listings.save(otherAccount);
        listings.setCurrentUsername("buyer");
        reopened.drafts.publish(id, listings, images);
        check(files.list("seller").size() == 1 && sellerAccount.getListings().isEmpty(),
                "A different or signed-out listing session cannot publish the draft");
        listings.setCurrentUsername("seller");
        CreateListingDataAccessInterface unavailableStore = new CreateListingDataAccessInterface() {
            @Override
            public Optional<User> getCurrentUser() {
                return Optional.of(sellerAccount);
            }

            @Override
            public void saveListing(Listing listing) throws IOException {
                throw new IOException("Test storage failure");
            }
        };
        reopened.drafts.publish(id, unavailableStore, images);
        check(reopened.draftsState.getMessage().startsWith("Couldn't save the listing")
                        && files.list("seller").get(0).getId().equals(id),
                "A storage failure must keep the draft available to retry");

        UUID otherDraft = reopened.drafts.save(null, complete);
        reopened.drafts.publish(id, listings, images);
        check("Listing published.".equals(reopened.draftsState.getMessage())
                        && reopened.draftsState.getDrafts().size() == 1
                        && files.list("seller").get(0).getId().equals(otherDraft),
                "Successful publication should remove only the selected draft");
        check(sellerAccount.getListings().size() == 1
                        && listings.getListing(sellerAccount.getListings().get(0).getId()).getPrice() == 25.50,
                "UC5 should persist the listing under the signed-in seller");
        reopened.drafts.publish(id, listings, images);
        check(sellerAccount.getListings().size() == 1, "A second click cannot publish a removed draft again");
        System.out.println("Bookmark and local draft integration checks passed.");
    }

    private static final class TestTables implements SupabaseTableOperations {
        private boolean saved;
        private int requests;

        @Override
        public String select(String table, Map<String, String> query, String token) {
            requests++;
            if ("listings".equals(table)) {
                check("token-a".equals(token) && "id".equals(query.get("select")), "Expected listing lookup");
                if ("eq.42".equals(query.get("id"))) {
                    return "[{\"id\":42}]";
                }
                return "[]";
            }
            check("bookmarks".equals(table), "Expected bookmarks table");
            if ("token-b".equals(token)) {
                check("eq.profile-b".equals(query.get("user_id")), "Expected buyer's filter");
                return "[]";
            }
            check("token-a".equals(token) && "eq.profile-a".equals(query.get("user_id")), "Expected seller's filter");
            if ("listing_id".equals(query.get("select"))) {
                check("eq.42".equals(query.get("listing_id")), "Expected membership lookup for this listing");
                return saved ? "[{\"listing_id\":42}]" : "[]";
            }
            check("listing_id,listings!inner(id,name,price)".equals(query.get("select")), "Expected joined fields");
            return saved ? "[{\"listing_id\":42,\"listings\":{\"id\":42,\"name\":\"Desk\",\"price\":2.50}}]" : "[]";
        }

        @Override
        public String insert(String table, Map<String, ?> values, String token) {
            requests++;
            check("token-a".equals(token) && "bookmarks".equals(table)
                    && values.equals(Map.of("user_id", "profile-a", "listing_id", 42)), "Unexpected bookmark insert");
            saved = true;
            return "[{\"listing_id\":42}]";
        }

        @Override
        public String delete(String table, Map<String, String> filters, String token) {
            requests++;
            check("token-a".equals(token) && "bookmarks".equals(table)
                    && filters.equals(Map.of("user_id", "eq.profile-a", "listing_id", "eq.42")), "Unexpected delete");
            saved = false;
            return "[{\"listing_id\":42}]";
        }

        @Override
        public String update(String table, Map<String, ?> values, Map<String, String> filters, String token) {
            throw new AssertionError("Unexpected update");
        }
    }

    private static void check(boolean passed, String message) {
        if (!passed) {
            throw new AssertionError(message);
        }
    }
}
