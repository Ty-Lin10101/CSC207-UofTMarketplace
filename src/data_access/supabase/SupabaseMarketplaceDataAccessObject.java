package data_access.supabase;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import data_access.MarketplaceStore;
import entity.Conversation;
import entity.Listing;
import entity.ListingBuilder;
import entity.Message;
import entity.Review;
import entity.User;
import entity.UserBuilder;
import use_case.DataAccessException;

/**
 * Stores accounts, listings and bookmarks in the team's Supabase project, so every copy of
 * the app shares the same marketplace. Passwords are checked inside the database and the
 * app keeps only a session token; the table layout is in {@code supabase/migrations}.
 *
 * @author Tony Lin
 */
public final class SupabaseMarketplaceDataAccessObject implements MarketplaceStore {

    private static final String PROFILE_COLUMNS =
            "username,first_name,last_name,campus,bio,profile_image,reviews!reviews_seller_fkey(stars)";
    private static final String LISTING_COLUMNS =
            "id,title,description,price,categories,condition,campus,status,photos,main_photo,posted_at";
    private static final String LISTING_WITH_SELLER = LISTING_COLUMNS + ",seller:users!listings_seller_fkey("
            + PROFILE_COLUMNS + ")";
    private static final String TOKEN = "p_token";

    private final SupabaseClient client;
    private String token;
    private String currentUsername;
    private String currentEmail;

    /**
     * Creates the data access object.
     *
     * @param client a client for the team's Supabase project
     */
    public SupabaseMarketplaceDataAccessObject(SupabaseClient client) {
        this.client = client;
    }

    /**
     * Checks that the project can be reached, so the app can fall back to offline mode if not.
     *
     * @throws IOException if Supabase can't be reached or the key is wrong
     */
    public void checkConnection() throws IOException {
        client.select("listings", "select=id&limit=1");
    }

    @Override
    public synchronized boolean existsByUsername(String username) {
        if (username == null) {
            return false;
        }
        return !rows(read(() -> client.select("users", "select=username&username=eq."
                + SupabaseClient.encode(username.trim().toLowerCase())))).isEmpty();
    }

    @Override
    public synchronized boolean existsByEmail(String email) {
        if (email == null) {
            return false;
        }
        return Boolean.TRUE.equals(read(() -> client.rpc("email_taken", args("p_email", email))));
    }

    @Override
    public synchronized void createAccount(User user, String password) {
        final Map<String, Object> arguments = args("p_username", user.getUsername());
        arguments.put("p_email", user.getEmail());
        arguments.put("p_password", password);
        arguments.put("p_first_name", user.getFirstName());
        arguments.put("p_last_name", user.getLastName());
        arguments.put("p_campus", user.getCampus());
        final Object newToken;
        try {
            newToken = client.rpc("sign_up", arguments);
        }
        catch (SupabaseClient.SupabaseException exception) {
            if (exception.isRejection()) {
                throw new IllegalArgumentException(exception.getMessage(), exception);
            }
            throw new DataAccessException("Sign-up failed: " + exception.getMessage(), exception);
        }
        catch (IOException exception) {
            throw new DataAccessException("Sign-up failed.", exception);
        }
        startSession(String.valueOf(newToken), user.getUsername(), user.getEmail());
    }

    @Override
    public synchronized User logIn(String email, String password) {
        final Map<String, Object> arguments = args("p_email", email);
        arguments.put("p_password", password);
        final List<Map<String, Object>> sessions = rows(read(() -> client.rpc("log_in", arguments)));
        if (sessions.isEmpty()) {
            return null;
        }
        final Map<String, Object> session = sessions.get(0);
        startSession(text(session.get("token")), text(session.get("username")), email);
        return getUser(currentUsername);
    }

    @Override
    public synchronized String getCurrentUsername() {
        return currentUsername;
    }

    @Override
    public synchronized void setCurrentUsername(String username) {
        if (username == null) {
            final String oldToken = token;
            token = null;
            currentUsername = null;
            currentEmail = null;
            if (oldToken != null) {
                read(() -> client.rpc("log_out", args(TOKEN, oldToken)));
            }
        }
        else {
            currentUsername = username.trim().toLowerCase();
        }
    }

    @Override
    public synchronized Optional<User> getCurrentUser() {
        return Optional.ofNullable(getUser(currentUsername));
    }

    @Override
    public synchronized User getUser(String username) {
        if (username == null) {
            return null;
        }
        final String name = username.trim().toLowerCase();
        final List<Map<String, Object>> profiles = rows(read(() -> client.select("users",
                "select=" + PROFILE_COLUMNS + "&username=eq." + SupabaseClient.encode(name))));
        if (profiles.isEmpty()) {
            return null;
        }
        final User user = toUser(profiles.get(0));
        final List<Listing> listings = new ArrayList<>();
        for (Map<String, Object> row : rows(read(() -> client.select("listings", "select=" + LISTING_COLUMNS
                + "&seller=eq." + SupabaseClient.encode(name) + "&order=posted_at.desc")))) {
            listings.add(toListing(row, user));
        }
        user.setListings(listings);
        if (name.equals(currentUsername) && token != null) {
            user.setEmail(currentEmail);
            user.setBookmarks(loadBookmarks());
        }
        return user;
    }

    @Override
    public synchronized void saveUser(User user) {
        if (token == null || user == null || !user.getUsername().equalsIgnoreCase(currentUsername)) {
            throw new IllegalStateException("Only the signed-in user's account can be saved.");
        }
        final List<Long> bookmarkIds = new ArrayList<>();
        for (Listing listing : user.getBookmarks()) {
            bookmarkIds.add((long) listing.getId());
        }
        final Map<String, Object> arguments = args(TOKEN, token);
        arguments.put("p_first_name", user.getFirstName());
        arguments.put("p_last_name", user.getLastName());
        arguments.put("p_campus", user.getCampus());
        arguments.put("p_bio", user.getBio());
        arguments.put("p_profile_image", user.getProfileImage());
        arguments.put("p_bookmarks", bookmarkIds);
        read(() -> client.rpc("save_my_account", arguments));
    }

    @Override
    public synchronized void saveListing(Listing listing) throws IOException {
        if (token == null) {
            throw new IOException("Log in to publish a listing.");
        }
        if (listing.getId() != 0) {
            throw new IOException("The listing already has an ID.");
        }
        final Map<String, Object> arguments = args(TOKEN, token);
        arguments.put("p_title", listing.getName());
        arguments.put("p_description", listing.getDescription());
        arguments.put("p_price", BigDecimal.valueOf(listing.getPrice()));
        arguments.put("p_categories", listing.getCategories());
        arguments.put("p_condition", listing.getCondition());
        arguments.put("p_campus", listing.getCampus());
        arguments.put("p_photos", listing.getImageGallery());
        arguments.put("p_main_photo", listing.getMainImage());
        final Object id = client.rpc("create_listing", arguments);
        if (!(id instanceof BigDecimal)) {
            throw new IOException("Supabase didn't return the new listing's ID.");
        }
        listing.setId(((BigDecimal) id).intValueExact());
        if (listing.getSeller() != null) {
            listing.getSeller().addListing(listing);
        }
    }

    @Override
    public synchronized Listing getListing(int listingId) {
        final List<Map<String, Object>> found = rows(read(() -> client.select("listings",
                "select=" + LISTING_WITH_SELLER + "&id=eq." + listingId)));
        if (found.isEmpty()) {
            return null;
        }
        return toListingWithSeller(found.get(0));
    }

    @Override
    public synchronized Listing getListingById(int listingId) {
        return getListing(listingId);
    }

    @Override
    public synchronized boolean isBookmarkedByCurrentUser(int listingId) {
        if (token == null) {
            return false;
        }
        for (Object id : list(read(() -> client.rpc("my_bookmarks", args(TOKEN, token))))) {
            if (id instanceof BigDecimal && ((BigDecimal) id).intValue() == listingId) {
                return true;
            }
        }
        return false;
    }

    @Override
    public synchronized List<Listing> findListingsByKeyword(String keyword) {
        String wanted = "";
        if (keyword != null) {
            wanted = keyword;
        }
        final Map<String, Object> arguments = args("p_keyword", wanted);
        final List<Listing> listings = new ArrayList<>();
        for (Map<String, Object> row : rows(read(() -> client.rpc("search_listings", arguments,
                "select=" + LISTING_WITH_SELLER)))) {
            listings.add(toListingWithSeller(row));
        }
        return listings;
    }

    // ----- Chat (by Tony Lin) -----

    @Override
    public synchronized long startConversation(int listingId) {
        if (token == null) {
            throw new IllegalArgumentException("Log in to send messages.");
        }
        final Map<String, Object> arguments = args(TOKEN, token);
        arguments.put("p_listing_id", listingId);
        return number(write("start_conversation", arguments)).longValue();
    }

    @Override
    public synchronized Conversation getConversation(long conversationId) {
        if (token == null) {
            return null;
        }
        final Map<String, Object> arguments = args(TOKEN, token);
        arguments.put("p_conversation_id", conversationId);
        final List<Map<String, Object>> found = rows(read(() -> client.rpc("my_conversations", arguments)));
        if (found.isEmpty()) {
            return null;
        }
        final Map<String, Object> messageArguments = args(TOKEN, token);
        messageArguments.put("p_conversation_id", conversationId);
        final List<Message> messages = new ArrayList<>();
        for (Map<String, Object> row : rows(read(() -> client.rpc("conversation_messages", messageArguments)))) {
            messages.add(new Message(decimal(row.get("id")).longValue(), text(row.get("sender")),
                    text(row.get("body")), time(row.get("sent_at"))));
        }
        return toConversation(found.get(0), messages);
    }

    @Override
    public synchronized List<Conversation> getConversations() {
        final List<Conversation> result = new ArrayList<>();
        if (token == null) {
            return result;
        }
        for (Map<String, Object> row : rows(read(() -> client.rpc("my_conversations", args(TOKEN, token))))) {
            final List<Message> latest = new ArrayList<>();
            if (row.get("last_message") != null) {
                latest.add(new Message(0, text(row.get("last_sender")), text(row.get("last_message")),
                        time(row.get("last_message_at"))));
            }
            result.add(toConversation(row, latest));
        }
        return result;
    }

    @Override
    public synchronized void sendMessage(long conversationId, String body) {
        if (token == null) {
            throw new IllegalArgumentException("Log in to send messages.");
        }
        final Map<String, Object> arguments = args(TOKEN, token);
        arguments.put("p_conversation_id", conversationId);
        arguments.put("p_body", body);
        write("send_message", arguments);
    }

    private Object write(String function, Map<String, Object> arguments) {
        try {
            return client.rpc(function, arguments);
        }
        catch (SupabaseClient.SupabaseException exception) {
            if (exception.isRejection()) {
                throw new IllegalArgumentException(exception.getMessage(), exception);
            }
            throw new DataAccessException("Supabase request failed: " + exception.getMessage(), exception);
        }
        catch (IOException exception) {
            throw new DataAccessException("Supabase request failed: " + exception.getMessage(), exception);
        }
    }

    private static Conversation toConversation(Map<String, Object> row, List<Message> messages) {
        final List<String> categories = new ArrayList<>();
        if (!text(row.get("listing_category")).isEmpty()) {
            categories.add(text(row.get("listing_category")));
        }
        final List<String> photos = new ArrayList<>();
        if (!text(row.get("listing_photo")).isEmpty()) {
            photos.add(text(row.get("listing_photo")));
        }
        final Listing listing = new ListingBuilder()
                .id(decimal(row.get("listing_id")).intValueExact())
                .name(text(row.get("listing_title")))
                .categories(categories)
                .imageGallery(photos)
                .build();
        final User other = new UserBuilder()
                .username(text(row.get("other_username")))
                .firstName(text(row.get("other_first_name")))
                .lastName(text(row.get("other_last_name")))
                .build();
        return new Conversation(decimal(row.get("id")).longValue(), listing, other,
                Boolean.TRUE.equals(row.get("i_am_seller")), messages, time(row.get("last_message_at")));
    }

    private static BigDecimal number(Object value) {
        if (!(value instanceof BigDecimal)) {
            throw new DataAccessException("Supabase didn't return an ID.", null);
        }
        return (BigDecimal) value;
    }

    private List<Listing> loadBookmarks() {
        final List<Object> ids = list(read(() -> client.rpc("my_bookmarks", args(TOKEN, token))));
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        final StringBuilder idList = new StringBuilder();
        for (Object id : ids) {
            if (idList.length() > 0) {
                idList.append(',');
            }
            idList.append(((BigDecimal) id).longValue());
        }
        final Map<Long, Listing> byId = new LinkedHashMap<>();
        for (Map<String, Object> row : rows(read(() -> client.select("listings",
                "select=" + LISTING_WITH_SELLER + "&id=in.(" + idList + ")")))) {
            final Listing listing = toListingWithSeller(row);
            byId.put((long) listing.getId(), listing);
        }
        // Keep the order the user saved them in.
        final List<Listing> bookmarks = new ArrayList<>();
        for (Object id : ids) {
            final Listing listing = byId.get(((BigDecimal) id).longValue());
            if (listing != null) {
                bookmarks.add(listing);
            }
        }
        return bookmarks;
    }

    private void startSession(String newToken, String username, String email) {
        token = newToken;
        currentUsername = username.trim().toLowerCase();
        currentEmail = email.trim().toLowerCase();
    }

    private static User toUser(Map<String, Object> row) {
        final User user = new UserBuilder()
                .username(text(row.get("username")))
                .firstName(text(row.get("first_name")))
                .lastName(text(row.get("last_name")))
                .campus(text(row.get("campus")))
                .bio(text(row.get("bio")))
                .profileImage(text(row.get("profile_image")))
                .build();
        final List<Review> reviews = new ArrayList<>();
        int number = 0;
        for (Map<String, Object> review : rows(row.get("reviews"))) {
            number++;
            reviews.add(new Review(String.valueOf(number), null, user, 0, decimal(review.get("stars")).floatValue(),
                    "", true, null));
        }
        user.setReviews(reviews);
        return user;
    }

    private static Listing toListingWithSeller(Map<String, Object> row) {
        User seller = null;
        if (row.get("seller") instanceof Map) {
            seller = toUser(map(row.get("seller")));
        }
        return toListing(row, seller);
    }

    private static Listing toListing(Map<String, Object> row, User seller) {
        Listing.Status status;
        try {
            status = Listing.Status.valueOf(text(row.get("status")));
        }
        catch (IllegalArgumentException exception) {
            status = Listing.Status.Active;
        }
        final List<String> photos = strings(row.get("photos"));
        final Listing listing = new ListingBuilder()
                .id(decimal(row.get("id")).intValueExact())
                .name(text(row.get("title")))
                .description(text(row.get("description")))
                .price(decimal(row.get("price")).doubleValue())
                .categories(strings(row.get("categories")))
                .condition(text(row.get("condition")))
                .campus(text(row.get("campus")))
                .status(status)
                .seller(seller)
                .timePosted(time(row.get("posted_at")))
                .imageGallery(photos)
                .build();
        final String mainPhoto = text(row.get("main_photo"));
        if (!mainPhoto.isEmpty() && photos.contains(mainPhoto)) {
            listing.setMainImage(mainPhoto);
        }
        return listing;
    }

    private static LocalDateTime time(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value.toString()).atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime();
        }
        catch (DateTimeParseException exception) {
            return null;
        }
    }

    private static Map<String, Object> args(String name, Object value) {
        final Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put(name, value);
        return arguments;
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString();
    }

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        return BigDecimal.ZERO;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object value) {
        if (value instanceof List) {
            return (List<Object>) value;
        }
        return Collections.emptyList();
    }

    private static List<Map<String, Object>> rows(Object value) {
        final List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : list(value)) {
            if (item instanceof Map) {
                result.add(map(item));
            }
        }
        return result;
    }

    private static List<String> strings(Object value) {
        final List<String> result = new ArrayList<>();
        for (Object item : list(value)) {
            if (item != null) {
                result.add(item.toString());
            }
        }
        return result;
    }

    private static Object read(Request request) {
        try {
            return request.send();
        }
        catch (IOException exception) {
            throw new DataAccessException("Supabase request failed: " + exception.getMessage(), exception);
        }
    }

    /** One call to Supabase. */
    private interface Request {
        Object send() throws IOException;
    }
}
