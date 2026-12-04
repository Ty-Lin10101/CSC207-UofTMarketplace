package app;

import Entities.Listing;
import Entities.User;
import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.LocalImageUploadGateway;
import data_access.LocalListingDraftStore;
import data_access.supabase.MarketplaceSession;
import database.SupabaseTableOperations;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
    public static void main(String[] args) throws IOException {
        testBookmarkCanBeAddedAndRemoved();
        testMissingListingShowsError();
        testDraftEditsSurviveReopening();
        testDraftsBelongToTheirSeller();
        testGuestCannotAccessSavedListings();
        testIncompleteDraftStaysSaved();
        testOtherAccountCannotPublishDraft();
        testFailedPublishCanBeRetried();
        testPublishedDraftIsRemoved();
        System.out.println("Bookmark and local draft integration checks passed.");
    }

    private static void testBookmarkCanBeAddedAndRemoved() throws IOException {
        TestSetup setup = new TestSetup();
        setup.seller.bookmark.execute(42);
        check(setup.seller.bookmarkState.isBookmarked(), "Expected a successful bookmark");

        setup.seller.bookmarks.execute();
        BookmarkedListingData item = setup.seller.bookmarksState.getBookmarks().get(0);
        check(item.getListingId() == 42 && item.getName().equals("Desk") && item.getPrice() == 2.5,
                "Expected the joined listing's ID, name and price");
        check("https://example.test/desk.jpg".equals(item.getMainImage()), "Expected the joined listing photo");
        setup.buyer.bookmarks.execute();
        check(setup.buyer.bookmarksState.getBookmarks().isEmpty(), "Bookmarks belong to one account");

        setup.seller.bookmark.execute(42);
        setup.seller.bookmarks.execute();
        check(!setup.seller.bookmarkState.isBookmarked(), "Expected the bookmark to be removed");
        check(setup.seller.bookmarksState.getBookmarks().isEmpty(), "Removed bookmark should disappear from the list");
    }

    private static void testMissingListingShowsError() throws IOException {
        TestSetup setup = new TestSetup();
        setup.seller.bookmark.execute(999);
        check(setup.seller.bookmarkState.getErrorMessage() != null, "Expected a missing listing message");
    }

    private static void testDraftEditsSurviveReopening() throws IOException {
        TestSetup setup = new TestSetup();
        UUID id = setup.seller.drafts.save(null, incompleteDesk());
        setup.seller.drafts.list();
        check(setup.seller.draftsState.getDrafts().get(0).getId().equals(id), "Expected the saved draft");

        CreateListingInputData edit = new CreateListingInputData("Updated desk", "", "2.", "", "", List.of());
        setup.seller.drafts.save(id, edit);
        SavedListingFeatures reopened = setup.reopenSellerFeatures();
        reopened.drafts.list();
        check(reopened.draftsState.getDrafts().size() == 1, "Editing should update the same draft");
        check(reopened.draftsState.getDrafts().get(0).getForm().getPrice().equals("2."),
                "An unfinished price should survive reopening");
    }

    private static void testDraftsBelongToTheirSeller() throws IOException {
        TestSetup setup = new TestSetup();
        UUID id = setup.seller.drafts.save(null, incompleteDesk());
        setup.buyer.drafts.list();
        check(setup.buyer.draftsState.getDrafts().isEmpty(), "Drafts should be private to their seller");

        setup.buyer.drafts.published("seller", id);
        setup.seller.drafts.list();
        check(setup.seller.draftsState.getDrafts().size() == 1, "Another seller cannot remove the draft");
    }

    private static void testGuestCannotAccessSavedListings() throws IOException {
        TestSetup setup = new TestSetup();
        setup.seller.drafts.save(null, incompleteDesk());
        SavedListingFeatures guest = new SavedListingFeatures(setup.tables, new MarketplaceSession(null, null, null),
                setup.files);
        guest.bookmarks.execute();
        guest.drafts.list();
        check(guest.bookmarksState.getMessage().startsWith("Log in"), "Guests should be asked to log in");
        check(guest.draftsState.getDrafts().isEmpty(), "Guests cannot read saved drafts");
        check(setup.tables.requests == 0, "Signed-out operations should not call the database");
    }

    private static void testIncompleteDraftStaysSaved() throws IOException {
        TestSetup setup = new TestSetup();
        UUID id = setup.seller.drafts.save(null, incompleteDesk());

        setup.seller.drafts.publish(id, setup.listings, setup.images);

        check("Enter a description.".equals(setup.seller.draftsState.getMessage()), "Expected UC5's validation message");
        check(setup.seller.draftsState.getDrafts().size() == 1, "The incomplete draft should still be visible");
        check(setup.files.list("seller").get(0).getId().equals(id), "The incomplete draft should still be saved");
        check(setup.sellerAccount.getListings().isEmpty(), "An incomplete draft should not become a listing");
    }

    private static void testOtherAccountCannotPublishDraft() throws IOException {
        TestSetup setup = new TestSetup();
        UUID id = setup.seller.drafts.save(null, completeDesk());
        User otherAccount = new User();
        otherAccount.setUsername("buyer");
        setup.listings.save(otherAccount);
        setup.listings.setCurrentUsername("buyer");

        setup.seller.drafts.publish(id, setup.listings, setup.images);

        check(setup.files.list("seller").size() == 1, "The seller's draft should stay saved");
        check(setup.sellerAccount.getListings().isEmpty() && otherAccount.getListings().isEmpty(),
                "A different account cannot publish the draft");
    }

    private static void testFailedPublishCanBeRetried() throws IOException {
        TestSetup setup = new TestSetup();
        UUID id = setup.seller.drafts.save(null, completeDesk());
        setup.seller.drafts.publish(id, new UnavailableListingStore(setup.sellerAccount), setup.images);
        check(setup.seller.draftsState.getMessage().startsWith("Couldn't save the listing"),
                "Expected UC5's storage failure message");
        check(setup.files.list("seller").get(0).getId().equals(id), "A storage failure should keep the saved draft");

        setup.seller.drafts.publish(id, setup.listings, setup.images);
        check(setup.sellerAccount.getListings().size() == 1, "Retrying should publish the saved draft");
    }

    private static void testPublishedDraftIsRemoved() throws IOException {
        TestSetup setup = new TestSetup();
        UUID id = setup.seller.drafts.save(null, completeDesk());
        UUID otherDraft = setup.seller.drafts.save(null, incompleteDesk());
        UUID sellerFolder = UUID.nameUUIDFromBytes("seller".getBytes(StandardCharsets.UTF_8));
        Path legacyDraft = setup.directory.resolve(sellerFolder.toString()).resolve(id + ".draft");
        Files.writeString(legacyDraft, Files.readString(legacyDraft)
                .replace("</properties>", "<entry key=\"campus\">St. George</entry>\n</properties>"));
        setup.sellerAccount.setCampus("Scarborough");
        SavedListingFeatures reopened = setup.reopenSellerFeatures();

        reopened.drafts.publish(id, setup.listings, setup.images);

        check("Listing published.".equals(reopened.draftsState.getMessage()), "Expected publication to succeed");
        check(reopened.draftsState.getDrafts().size() == 1 && setup.files.list("seller").get(0).getId().equals(otherDraft),
                "Publication should remove only the selected draft");
        check(setup.sellerAccount.getListings().size() == 1, "Expected one published listing for the seller");
        int listingId = setup.sellerAccount.getListings().get(0).getId();
        check(setup.listings.getListing(listingId).getPrice() == 25.50, "Expected UC5 to save the draft's price");
        check("Scarborough".equals(setup.listings.getListing(listingId).getCampus()),
                "Expected an older draft to use the seller's current campus");

        reopened.drafts.publish(id, setup.listings, setup.images);
        check(setup.sellerAccount.getListings().size() == 1, "A second click cannot publish a removed draft again");
    }

    private static CreateListingInputData incompleteDesk() {
        return new CreateListingInputData("Desk", "", "", "", "", List.of());
    }

    private static CreateListingInputData completeDesk() {
        return new CreateListingInputData("Desk", "Wooden desk", "25.50", "Furniture", "Used", List.of());
    }

    private static final class TestSetup {
        private final Path directory;
        private final LocalListingDraftStore files;
        private final TestTables tables = new TestTables();
        private final MarketplaceSession sellerSession = new MarketplaceSession("profile-a", "seller", "token-a");
        private final SavedListingFeatures seller;
        private final SavedListingFeatures buyer;
        private final User sellerAccount = new User();
        private final InMemoryMarketplaceDataAccessObject listings;
        private final LocalImageUploadGateway images;

        private TestSetup() throws IOException {
            directory = Files.createTempDirectory("saved-listing-test");
            files = new LocalListingDraftStore(directory);
            seller = new SavedListingFeatures(tables, sellerSession, files);
            MarketplaceSession buyerSession = new MarketplaceSession("profile-b", "buyer", "token-b");
            buyer = new SavedListingFeatures(tables, buyerSession, files);
            sellerAccount.setUsername("seller");
            sellerAccount.setCampus("Mississauga");
            listings = new InMemoryMarketplaceDataAccessObject(sellerAccount);
            images = new LocalImageUploadGateway(directory.resolve("images"));
        }

        private SavedListingFeatures reopenSellerFeatures() {
            return new SavedListingFeatures(tables, sellerSession, new LocalListingDraftStore(directory));
        }
    }

    private static final class UnavailableListingStore implements CreateListingDataAccessInterface {
        private final User seller;

        private UnavailableListingStore(User seller) {
            this.seller = seller;
        }

        @Override
        public Optional<User> getCurrentUser() {
            return Optional.of(seller);
        }

        @Override
        public void saveListing(Listing listing) throws IOException {
            throw new IOException("Test storage failure");
        }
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
            check("listing_id,listings!inner(id,name,price,listing_images(storage_path,is_main))"
                    .equals(query.get("select")), "Expected joined fields and photo");
            check("is_main.desc.nullslast,id.asc".equals(query.get("listings.listing_images.order"))
                    && "1".equals(query.get("listings.listing_images.limit")), "Expected one prioritized photo");
            return saved ? "[{\"listing_id\":42,\"listings\":{\"id\":42,\"name\":\"Desk\",\"price\":2.50,"
                    + "\"listing_images\":[{\"storage_path\":\"https://example.test/desk.jpg\",\"is_main\":true}]}}]" : "[]";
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
