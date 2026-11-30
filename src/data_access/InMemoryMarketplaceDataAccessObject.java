package data_access;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import entity.Conversation;
import entity.Listing;
import entity.Message;
import entity.User;

/**
 * One in-memory store shared by every use case, so a listing created by one user
 * can be searched, opened and bookmarked by another. Data lasts until the app closes.
 *
 * @author Tony Lin
 */
public final class InMemoryMarketplaceDataAccessObject implements MarketplaceStore {

    private final Map<String, User> usersByUsername = new LinkedHashMap<>();
    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private final Map<Long, ChatRecord> chats = new LinkedHashMap<>();
    private String currentUsername;
    private int nextListingId = 1;
    private long nextChatId = 1;
    private long nextMessageId = 1;

    @Override
    public synchronized boolean existsByUsername(String username) {
        return username != null && usersByUsername.containsKey(normalize(username));
    }

    @Override
    public synchronized boolean existsByEmail(String email) {
        return getByEmail(email) != null;
    }

    /**
     * Adds or replaces a user, keeping whatever password hash it already has.
     *
     * @param user the user
     */
    public synchronized void save(User user) {
        usersByUsername.put(normalize(user.getUsername()), user);
    }

    @Override
    public synchronized void createAccount(User user, String password) {
        if (existsByUsername(user.getUsername())) {
            throw new IllegalArgumentException("Username is already taken.");
        }
        if (existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException("An account with this UofT email already exists.");
        }
        user.setPassword(password);
        save(user);
        setCurrentUsername(user.getUsername());
    }

    @Override
    public synchronized User logIn(String email, String password) {
        final User user = getByEmail(email);
        if (user == null || !user.checkPassword(password)) {
            return null;
        }
        setCurrentUsername(user.getUsername());
        return user;
    }

    /**
     * Finds a user by email, ignoring case.
     *
     * @param email the email
     * @return the user, or null
     */
    public synchronized User getByEmail(String email) {
        User match = null;
        if (email != null) {
            final String wanted = normalize(email);
            for (User user : usersByUsername.values()) {
                if (user.getEmail() != null && normalize(user.getEmail()).equals(wanted)) {
                    match = user;
                    break;
                }
            }
        }
        return match;
    }

    @Override
    public synchronized void setCurrentUsername(String username) {
        if (username == null) {
            currentUsername = null;
        }
        else {
            currentUsername = normalize(username);
        }
    }

    @Override
    public synchronized String getCurrentUsername() {
        return currentUsername;
    }

    @Override
    public synchronized User getUser(String username) {
        if (username == null) {
            return null;
        }
        return usersByUsername.get(normalize(username));
    }

    @Override
    public synchronized void saveUser(User user) {
        save(user);
    }

    @Override
    public synchronized Optional<User> getCurrentUser() {
        return Optional.ofNullable(getUser(currentUsername));
    }

    @Override
    public synchronized void saveListing(Listing listing) throws IOException {
        final User seller = listing.getSeller();
        if (seller == null || getUser(seller.getUsername()) != seller) {
            throw new IOException("The listing's seller doesn't have an account.");
        }
        if (listing.getId() != 0) {
            throw new IOException("The listing already has an ID.");
        }
        listing.setId(nextListingId);
        nextListingId++;
        seller.addListing(listing);
        listings.put(listing.getId(), listing);
    }

    @Override
    public synchronized Listing getListing(int listingId) {
        return listings.get(listingId);
    }

    @Override
    public synchronized Listing getListingById(int listingId) {
        return getListing(listingId);
    }

    @Override
    public synchronized boolean isBookmarkedByCurrentUser(int listingId) {
        final User user = getUser(currentUsername);
        final Listing listing = listings.get(listingId);
        return user != null && listing != null && user.hasBookmark(listing);
    }

    @Override
    public synchronized List<Listing> findListingsByKeyword(String keyword) {
        String wanted = "";
        if (keyword != null) {
            wanted = normalize(keyword);
        }
        final List<Listing> matches = new ArrayList<>();
        for (Listing listing : listings.values()) {
            if (wanted.isEmpty() || searchableText(listing).contains(wanted)) {
                matches.add(listing);
            }
        }
        return matches;
    }

    private static String searchableText(Listing listing) {
        final StringBuilder text = new StringBuilder();
        text.append(listing.getName()).append(' ').append(listing.getDescription());
        for (String category : listing.getCategories()) {
            text.append(' ').append(category);
        }
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    // ----- Chat (by Tony Lin) -----

    @Override
    public synchronized long startConversation(int listingId) {
        final User buyer = getUser(currentUsername);
        final Listing listing = listings.get(listingId);
        if (buyer == null) {
            throw new IllegalArgumentException("Log in to send messages.");
        }
        if (listing == null) {
            throw new IllegalArgumentException("This listing is no longer available.");
        }
        final String seller = normalize(listing.getSeller().getUsername());
        if (seller.equals(currentUsername)) {
            throw new IllegalArgumentException("This is your own listing.");
        }
        for (ChatRecord chat : chats.values()) {
            if (chat.listingId == listingId && chat.buyer.equals(currentUsername)) {
                return chat.id;
            }
        }
        final ChatRecord chat = new ChatRecord(nextChatId, listingId, currentUsername, seller, LocalDateTime.now());
        nextChatId++;
        chats.put(chat.id, chat);
        return chat.id;
    }

    @Override
    public synchronized Conversation getConversation(long conversationId) {
        final ChatRecord chat = chats.get(conversationId);
        if (chat == null || !chat.includes(currentUsername) || listings.get(chat.listingId) == null) {
            return null;
        }
        return toConversation(chat, chat.messages);
    }

    @Override
    public synchronized List<Conversation> getConversations() {
        final List<ChatRecord> mine = new ArrayList<>();
        for (ChatRecord chat : chats.values()) {
            if (chat.includes(currentUsername) && listings.get(chat.listingId) != null) {
                mine.add(chat);
            }
        }
        mine.sort((first, second) -> second.lastActivity.compareTo(first.lastActivity));
        final List<Conversation> result = new ArrayList<>();
        for (ChatRecord chat : mine) {
            final List<Message> latest = new ArrayList<>();
            if (!chat.messages.isEmpty()) {
                latest.add(chat.messages.get(chat.messages.size() - 1));
            }
            result.add(toConversation(chat, latest));
        }
        return result;
    }

    @Override
    public synchronized void sendMessage(long conversationId, String body) {
        final ChatRecord chat = chats.get(conversationId);
        if (chat == null || !chat.includes(currentUsername)) {
            throw new IllegalArgumentException("This conversation is no longer available.");
        }
        addMessage(chat, currentUsername, body, LocalDateTime.now());
    }

    /**
     * Adds a message as any participant, for sample data.
     *
     * @param conversationId the conversation
     * @param senderUsername who sent it
     * @param body the text
     * @param sentAt when it was sent
     */
    public synchronized void addSampleMessage(long conversationId, String senderUsername, String body,
                                              LocalDateTime sentAt) {
        addMessage(chats.get(conversationId), normalize(senderUsername), body, sentAt);
    }

    private void addMessage(ChatRecord chat, String sender, String body, LocalDateTime sentAt) {
        chat.messages.add(new Message(nextMessageId, sender, body, sentAt));
        nextMessageId++;
        chat.lastActivity = sentAt;
    }

    private Conversation toConversation(ChatRecord chat, List<Message> messages) {
        final boolean viewerIsSeller = chat.seller.equals(currentUsername);
        String other = chat.seller;
        if (viewerIsSeller) {
            other = chat.buyer;
        }
        return new Conversation(chat.id, listings.get(chat.listingId), getUser(other), viewerIsSeller, messages,
                chat.lastActivity);
    }

    /** A stored chat. */
    private static final class ChatRecord {
        private final long id;
        private final int listingId;
        private final String buyer;
        private final String seller;
        private final List<Message> messages = new ArrayList<>();
        private LocalDateTime lastActivity;

        ChatRecord(long id, int listingId, String buyer, String seller, LocalDateTime created) {
            this.id = id;
            this.listingId = listingId;
            this.buyer = buyer;
            this.seller = seller;
            this.lastActivity = created;
        }

        boolean includes(String username) {
            return buyer.equals(username) || seller.equals(username);
        }
    }
}
