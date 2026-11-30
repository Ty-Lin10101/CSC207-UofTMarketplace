package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import entity.Listing;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.DataAccessException;

class SupabaseMarketplaceDataAccessObjectTest {
    private static final String TOKEN = "11111111-2222-3333-4444-555555555555";
    private static final String MAYA = "{\"username\":\"mayachen\",\"first_name\":\"Maya\",\"last_name\":\"Chen\","
            + "\"campus\":\"St. George\",\"bio\":\"Hi\",\"profile_image\":\"\","
            + "\"reviews\":[{\"stars\":5},{\"stars\":4.5}]}";
    private static final String TEXTBOOK = "{\"id\":1,\"title\":\"CSC207 textbook\",\"description\":\"Clean\","
            + "\"price\":35.00,\"categories\":[\"Books\"],\"condition\":\"Good\",\"campus\":\"St. George\","
            + "\"status\":\"Active\",\"photos\":[\"https://x/a.png\",\"https://x/b.png\"],"
            + "\"main_photo\":\"https://x/b.png\",\"posted_at\":\"2026-11-30T16:41:32.151964+00:00\"";

    private FakeSupabase fake;
    private SupabaseMarketplaceDataAccessObject store;

    @BeforeEach
    void setUp() {
        fake = new FakeSupabase();
        store = new SupabaseMarketplaceDataAccessObject(fake.client("sb_publishable_test"));
    }

    private void answerDemoUser() {
        fake.answer("GET /rest/v1/users?select=", 200, "[{\"username\":\"demo\",\"first_name\":\"Demo\","
                + "\"last_name\":\"Student\",\"campus\":\"St. George\",\"bio\":\"\",\"profile_image\":\"\","
                + "\"reviews\":[]}]");
        fake.answer("GET /rest/v1/listings?select=id,title,description,price,categories,condition,campus,status,"
                + "photos,main_photo,posted_at&seller=eq.", 200, "[]");
        fake.answer("POST /rest/v1/rpc/my_bookmarks", 200, "[1]");
        fake.answer("GET /rest/v1/listings?select=id,title,description,price,categories,condition,campus,status,"
                + "photos,main_photo,posted_at,seller:", 200, "[" + TEXTBOOK + ",\"seller\":" + MAYA + "}]");
    }

    private void logIn() {
        fake.answer("POST /rest/v1/rpc/log_in", 200, "[{\"token\":\"" + TOKEN + "\",\"username\":\"demo\"}]");
        answerDemoUser();
        assertTrue(store.logIn("demo@mail.utoronto.ca", "Password1!") != null);
    }

    @Test
    void logInSendsThePasswordToTheDatabaseAndLoadsTheAccount() {
        logIn();
        assertEquals("Password1!", fake.last("POST /rest/v1/rpc/log_in").json().get("p_password"));
        assertEquals("demo", store.getCurrentUsername());
        final User user = store.getCurrentUser().orElseThrow();
        assertEquals("Demo", user.getFirstName());
        assertEquals("demo@mail.utoronto.ca", user.getEmail());
        assertEquals(1, user.getBookmarks().size());
        assertEquals(TOKEN, fake.last("POST /rest/v1/rpc/my_bookmarks").json().get("p_token"));
    }

    @Test
    void wrongPasswordReturnsNull() {
        fake.answer("POST /rest/v1/rpc/log_in", 200, "[]");
        assertNull(store.logIn("demo@mail.utoronto.ca", "nope"));
        assertNull(store.getCurrentUsername());
    }

    @Test
    void listingRowsBecomeEntitiesWithSellerAndRating() {
        fake.answer("GET /rest/v1/listings?select=", 200, "[" + TEXTBOOK + ",\"seller\":" + MAYA + "}]");
        final Listing listing = store.getListingById(1);
        assertEquals("CSC207 textbook", listing.getName());
        assertEquals(35.0, listing.getPrice(), 0.001);
        assertEquals(List.of("Books"), listing.getCategories());
        assertEquals(Listing.Status.Active, listing.getStatus());
        assertEquals("https://x/b.png", listing.getMainImage());
        assertEquals(2, listing.getImageGallery().size());
        assertEquals(OffsetDateTime.parse("2026-11-30T16:41:32.151964+00:00")
                .atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime(), listing.getTimePosted());
        assertEquals("Maya", listing.getSeller().getFirstName());
        assertEquals(4.75f, listing.getSeller().getUserRating(), 0.001f);
        assertTrue(fake.last("GET /rest/v1/listings").url.contains("&id=eq.1"));
    }

    @Test
    void missingListingIsNull() {
        fake.answer("GET /rest/v1/listings?select=", 200, "[]");
        assertNull(store.getListing(99));
    }

    @Test
    void oddRowValuesFallBackSafely() {
        fake.answer("GET /rest/v1/listings?select=", 200, "[{\"id\":2,\"title\":\"Box\",\"price\":0,"
                + "\"status\":\"Unknown\",\"posted_at\":\"not a date\",\"main_photo\":\"elsewhere.png\","
                + "\"photos\":null,\"categories\":[null,\"Other\"],\"seller\":null}]");
        final Listing listing = store.getListing(2);
        assertEquals(Listing.Status.Active, listing.getStatus());
        assertNull(listing.getTimePosted());
        assertNull(listing.getMainImage());
        assertNull(listing.getSeller());
        assertEquals(List.of("Other"), listing.getCategories());
    }

    @Test
    void searchCallsTheDatabaseFunctionWithSellerDetails() {
        fake.answer("POST /rest/v1/rpc/search_listings", 200, "[" + TEXTBOOK + ",\"seller\":" + MAYA + "}]");
        final List<Listing> found = store.findListingsByKeyword("textbook");
        assertEquals(1, found.size());
        final FakeSupabase.Sent request = fake.last("POST /rest/v1/rpc/search_listings");
        assertEquals("textbook", request.json().get("p_keyword"));
        assertTrue(request.url.contains("select=") && request.url.contains("seller:users"));
        store.findListingsByKeyword(null);
        assertEquals("", fake.last("POST /rest/v1/rpc/search_listings").json().get("p_keyword"));
    }

    @Test
    void signUpStartsASessionAndRejectionsBecomeMessages() {
        fake.answer("POST /rest/v1/rpc/sign_up", 200, "\"" + TOKEN + "\"");
        final User user = new UserBuilder().username("Tyler").email("Tyler@Mail.UToronto.ca").firstName("Tyler")
                .lastName("Lin").campus("St. George").build();
        store.createAccount(user, "Secret1!");
        assertEquals("tyler", store.getCurrentUsername());
        assertEquals("Secret1!", fake.last("POST /rest/v1/rpc/sign_up").json().get("p_password"));

        fake.answer("POST /rest/v1/rpc/sign_up", 409, "{\"message\":\"Username is already taken.\"}");
        final IllegalArgumentException taken = assertThrows(IllegalArgumentException.class,
                () -> store.createAccount(user, "Secret1!"));
        assertEquals("Username is already taken.", taken.getMessage());

        fake.answer("POST /rest/v1/rpc/sign_up", 503, "{\"message\":\"down\"}");
        assertThrows(DataAccessException.class, () -> store.createAccount(user, "Secret1!"));
        fake.offline = true;
        assertThrows(DataAccessException.class, () -> store.createAccount(user, "Secret1!"));
    }

    @Test
    void usernameAndEmailChecks() {
        fake.answer("GET /rest/v1/users?select=username", 200, "[{\"username\":\"demo\"}]");
        fake.answer("POST /rest/v1/rpc/email_taken", 200, "false");
        assertTrue(store.existsByUsername(" Demo "));
        assertTrue(fake.last("GET /rest/v1/users").url.endsWith("username=eq.demo"));
        assertFalse(store.existsByEmail("new@mail.utoronto.ca"));
        assertFalse(store.existsByUsername(null));
        assertFalse(store.existsByEmail(null));
    }

    @Test
    void savingTheAccountSendsProfileAndBookmarks() {
        logIn();
        fake.answer("POST /rest/v1/rpc/save_my_account", 204, "");
        final User user = store.getUser("demo");
        user.setBio("New bio");
        store.saveUser(user);
        final java.util.Map<?, ?> sent = fake.last("POST /rest/v1/rpc/save_my_account").json();
        assertEquals("New bio", sent.get("p_bio"));
        assertEquals(List.of(new BigDecimal("1")), sent.get("p_bookmarks"));
        assertThrows(IllegalStateException.class, () -> store.saveUser(new UserBuilder().username("other").build()));
    }

    @Test
    void bookmarkStateComesFromTheSession() {
        assertFalse(store.isBookmarkedByCurrentUser(1));
        logIn();
        assertTrue(store.isBookmarkedByCurrentUser(1));
        assertFalse(store.isBookmarkedByCurrentUser(2));
    }

    @Test
    void publishingAssignsTheNewId() throws IOException {
        final Listing unsigned = new ListingBuilder().name("Lamp").build();
        assertThrows(IOException.class, () -> store.saveListing(unsigned));
        logIn();
        fake.answer("POST /rest/v1/rpc/create_listing", 200, "13");
        final User seller = store.getCurrentUser().orElseThrow();
        final Listing lamp = new ListingBuilder().name("Lamp").price(12.5).categories(List.of("Home"))
                .seller(seller).imageGallery(List.of("https://x/lamp.png")).timePosted(LocalDateTime.now()).build();
        store.saveListing(lamp);
        assertEquals(13, lamp.getId());
        assertEquals(1, seller.getListings().size());
        final java.util.Map<?, ?> sent = fake.last("POST /rest/v1/rpc/create_listing").json();
        assertEquals(new BigDecimal("12.5"), sent.get("p_price"));
        assertEquals(List.of("https://x/lamp.png"), sent.get("p_photos"));
        assertEquals("https://x/lamp.png", sent.get("p_main_photo"));
        assertThrows(IOException.class, () -> store.saveListing(lamp));
        fake.answer("POST /rest/v1/rpc/create_listing", 200, "\"oops\"");
        assertThrows(IOException.class, () -> store.saveListing(new ListingBuilder().name("Desk").build()));
    }

    @Test
    void logOutEndsTheRemoteSession() {
        logIn();
        fake.answer("POST /rest/v1/rpc/log_out", 204, "");
        store.setCurrentUsername(null);
        assertNull(store.getCurrentUsername());
        assertEquals(TOKEN, fake.last("POST /rest/v1/rpc/log_out").json().get("p_token"));
        assertFalse(store.getCurrentUser().isPresent());
        store.setCurrentUsername("Someone");
        assertEquals("someone", store.getCurrentUsername());
    }

    @Test
    void unknownUserIsNullAndNetworkFailuresAreReported() throws IOException {
        fake.answer("GET /rest/v1/users?select=", 200, "[]");
        assertNull(store.getUser("ghost"));
        assertNull(store.getUser(null));
        fake.answer("GET /rest/v1/listings?select=id&limit=1", 200, "[]");
        store.checkConnection();
        fake.offline = true;
        assertThrows(IOException.class, store::checkConnection);
        assertThrows(DataAccessException.class, () -> store.findListingsByKeyword("lamp"));
    }

    private static final String CHAT_ROW = "{\"id\":7,\"listing_id\":1,\"listing_title\":\"CSC207 textbook\","
            + "\"listing_photo\":\"https://x/b.png\",\"listing_category\":\"Books\",\"other_username\":\"mayachen\","
            + "\"other_first_name\":\"Maya\",\"other_last_name\":\"Chen\",\"i_am_seller\":false,"
            + "\"last_message\":\"See you in the lobby.\",\"last_sender\":\"mayachen\","
            + "\"last_message_at\":\"2026-11-30T18:00:00+00:00\",\"message_count\":2}";

    @Test
    void chatCallsTheSessionCheckedFunctions() {
        assertThrows(IllegalArgumentException.class, () -> store.startConversation(1));
        assertNull(store.getConversation(7));
        assertTrue(store.getConversations().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> store.sendMessage(7, "hi"));

        logIn();
        fake.answer("POST /rest/v1/rpc/start_conversation", 200, "7");
        assertEquals(7L, store.startConversation(1));
        assertEquals(new BigDecimal("1"), fake.last("POST /rest/v1/rpc/start_conversation").json().get("p_listing_id"));

        fake.answer("POST /rest/v1/rpc/my_conversations", 200, "[" + CHAT_ROW + "]");
        fake.answer("POST /rest/v1/rpc/conversation_messages", 200,
                "[{\"id\":1,\"sender\":\"demo\",\"body\":\"Hi!\",\"sent_at\":\"2026-11-30T17:50:00+00:00\"},"
                + "{\"id\":2,\"sender\":\"mayachen\",\"body\":\"See you in the lobby.\","
                + "\"sent_at\":\"2026-11-30T18:00:00+00:00\"}]");
        final entity.Conversation chat = store.getConversation(7);
        assertEquals(7L, chat.getId());
        assertEquals("CSC207 textbook", chat.getListing().getName());
        assertEquals("https://x/b.png", chat.getListing().getMainImage());
        assertEquals("Maya", chat.getOtherPerson().getFirstName());
        assertFalse(chat.isViewerSeller());
        assertEquals(2, chat.getMessages().size());
        assertEquals("demo", chat.getMessages().get(0).getSenderUsername());
        assertEquals(new BigDecimal("7"), fake.last("POST /rest/v1/rpc/conversation_messages").json()
                .get("p_conversation_id"));

        final List<entity.Conversation> inbox = store.getConversations();
        assertEquals(1, inbox.size());
        assertEquals("See you in the lobby.", inbox.get(0).getLastMessage().getBody());
        assertFalse(fake.last("POST /rest/v1/rpc/my_conversations").json().containsKey("p_conversation_id"));

        fake.answer("POST /rest/v1/rpc/send_message", 200, "3");
        store.sendMessage(7, "Thanks!");
        assertEquals("Thanks!", fake.last("POST /rest/v1/rpc/send_message").json().get("p_body"));
    }

    @Test
    void chatRejectionsBecomeMessagesAndMissingChatsAreNull() {
        logIn();
        fake.answer("POST /rest/v1/rpc/start_conversation", 400, "{\"message\":\"This is your own listing.\"}");
        final IllegalArgumentException own = assertThrows(IllegalArgumentException.class,
            () -> store.startConversation(8));
        assertEquals("This is your own listing.", own.getMessage());
        fake.answer("POST /rest/v1/rpc/send_message", 403,
                "{\"message\":\"This conversation is no longer available.\"}");
        assertThrows(IllegalArgumentException.class, () -> store.sendMessage(9, "hi"));
        fake.answer("POST /rest/v1/rpc/my_conversations", 200, "[{\"id\":8,\"listing_id\":2,\"listing_title\":\"Box\","
                + "\"listing_photo\":null,\"listing_category\":\"\",\"other_username\":\"sofiar\","
                + "\"i_am_seller\":true,\"last_message\":null,\"last_message_at\":\"2026-11-30T18:00:00+00:00\"}]");
        assertNull(store.getConversations().get(0).getLastMessage());
        assertTrue(store.getConversations().get(0).isViewerSeller());
        fake.answer("POST /rest/v1/rpc/my_conversations", 200, "[]");
        assertNull(store.getConversation(99));
        fake.answer("POST /rest/v1/rpc/start_conversation", 200, "\"oops\"");
        assertThrows(DataAccessException.class, () -> store.startConversation(1));
        fake.offline = true;
        assertThrows(DataAccessException.class, () -> store.sendMessage(7, "hi"));
    }
}
