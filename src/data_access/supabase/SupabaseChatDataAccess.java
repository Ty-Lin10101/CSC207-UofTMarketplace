package data_access.supabase;

import database.SupabaseRestClient;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import use_case.chat.ChatDataAccess;
import use_case.chat.ChatMessage;
import use_case.chat.Conversation;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Uses the signed-in user's token so Supabase can enforce participant access. */
public final class SupabaseChatDataAccess implements ChatDataAccess {
    private static final String CONVERSATION_FIELDS = "id,listing_id,buyer_id,seller_id,listings(name)";
    private static final String MESSAGE_FIELDS = "body,sender_id,created_at";

    private final SupabaseTable conversations;
    private final SupabaseTable messages;
    private final SupabaseTable listings;
    private final SupabaseTable profiles;
    private final MarketplaceSession session;

    public SupabaseChatDataAccess(SupabaseTableOperations operations, MarketplaceSession session) {
        this.conversations = new SupabaseTable(operations, "conversations");
        this.messages = new SupabaseTable(operations, "messages");
        this.listings = new SupabaseTable(operations, "listings");
        this.profiles = new SupabaseTable(operations, "profiles");
        this.session = session;
    }

    @Override
    public List<Conversation> getInbox() throws IOException {
        String userId = signedInId();
        List<Map<?, ?>> rows = readRows(conversations.select(Map.of("select", CONVERSATION_FIELDS,
                "or", "(buyer_id.eq." + userId + ",seller_id.eq." + userId + ")",
                "order", "id.desc"), token()));
        Set<String> participants = new LinkedHashSet<>();
        for (Map<?, ?> row : rows) {
            participants.add(otherParticipant(row, userId));
        }
        Map<String, String> usernames = usernames(participants);
        List<Conversation> inbox = new ArrayList<>();
        for (Map<?, ?> row : rows) {
            String participant = usernames.getOrDefault(otherParticipant(row, userId), "Marketplace user");
            Object listing = row.get("listings");
            String title = listing instanceof Map ? string((Map<?, ?>) listing, "name") : "Listing";
            inbox.add(new Conversation(id(row), listingId(row), title, participant));
        }
        return inbox;
    }

    @Override
    public Conversation openListingConversation(int listingId) throws IOException {
        String buyerId = signedInId();
        List<Map<?, ?>> listingRows = readRows(listings.select(Map.of("select", "name,seller_id",
                "id", "eq." + listingId, "limit", "1"), token()));
        if (listingRows.isEmpty()) {
            return null;
        }
        Map<?, ?> listing = listingRows.get(0);
        String sellerId = uuid(listing, "seller_id");
        if (buyerId.equals(sellerId)) {
            return null;
        }

        List<Map<?, ?>> rows = findConversation(listingId, buyerId);
        if (rows.isEmpty()) {
            try {
                rows = readRows(conversations.insert(Map.of("listing_id", listingId, "buyer_id", buyerId,
                        "seller_id", sellerId), token()));
            } catch (SupabaseRestClient.RequestException exception) {
                if (exception.getStatusCode() != 409) {
                    throw exception;
                }
                rows = findConversation(listingId, buyerId);
                if (rows.isEmpty()) {
                    throw exception;
                }
            }
        }
        Map<?, ?> conversation = oneRow(rows);
        String participant = otherParticipant(conversation, buyerId);
        return new Conversation(id(conversation), listingId, string(listing, "name"),
                usernames(Set.of(participant)).getOrDefault(participant, "Marketplace user"));
    }

    @Override
    public List<ChatMessage> getRecentMessages(long conversationId) throws IOException {
        String userId = signedInId();
        List<Map<?, ?>> rows = readRows(messages.select(Map.of("select", MESSAGE_FIELDS,
                "conversation_id", "eq." + conversationId, "order", "id.desc", "limit", "100"), token()));
        List<ChatMessage> result = new ArrayList<>();
        for (Map<?, ?> row : rows) {
            result.add(message(row, userId));
        }
        Collections.reverse(result);
        return result;
    }

    @Override
    public ChatMessage sendMessage(long conversationId, String body) throws IOException {
        String userId = signedInId();
        Map<?, ?> row = oneRow(readRows(messages.insert(Map.of("conversation_id", conversationId,
                "sender_id", userId, "body", body), token())));
        return message(row, userId);
    }

    private List<Map<?, ?>> findConversation(int listingId, String buyerId) throws IOException {
        return readRows(conversations.select(Map.of("select", "id,buyer_id,seller_id",
                "listing_id", "eq." + listingId, "buyer_id", "eq." + buyerId, "limit", "1"), token()));
    }

    private Map<String, String> usernames(Set<String> ids) throws IOException {
        Map<String, String> names = new HashMap<>();
        if (!ids.isEmpty()) {
            List<Map<?, ?>> rows = readRows(profiles.select(Map.of("select", "id,username",
                    "id", "in.(" + String.join(",", ids) + ")"), token()));
            for (Map<?, ?> row : rows) {
                names.put(uuid(row, "id"), string(row, "username"));
            }
        }
        return names;
    }

    private static String otherParticipant(Map<?, ?> row, String userId) throws IOException {
        String buyer = uuid(row, "buyer_id");
        String seller = uuid(row, "seller_id");
        if (buyer.equals(userId)) {
            return seller;
        }
        if (seller.equals(userId)) {
            return buyer;
        }
        throw new IOException("Conversation is unavailable for the signed-in account.");
    }

    private String signedInId() throws IOException {
        if (!session.isSignedIn()) {
            throw new IOException("Sign in to use Messages.");
        }
        return parseUuid(session.getProfileId());
    }

    private String token() {
        return session.getAccessToken();
    }

    private static ChatMessage message(Map<?, ?> row, String userId) throws IOException {
        try {
            return new ChatMessage(string(row, "body"), userId.equals(uuid(row, "sender_id")),
                    OffsetDateTime.parse(string(row, "created_at")).toInstant());
        } catch (DateTimeParseException exception) {
            throw new IOException("Invalid message timestamp.", exception);
        }
    }

    private static long id(Map<?, ?> row) throws IOException {
        Object value = row.get("id");
        if (value instanceof BigDecimal) {
            try {
                return ((BigDecimal) value).longValueExact();
            } catch (ArithmeticException exception) {
                throw new IOException("Invalid conversation ID.", exception);
            }
        }
        throw new IOException("Missing conversation ID.");
    }

    private static int listingId(Map<?, ?> row) {
        Object value = row.get("listing_id");
        if (value instanceof BigDecimal) {
            try {
                return ((BigDecimal) value).intValueExact();
            } catch (ArithmeticException exception) {
                // Keep the conversation available if the listing ID cannot be opened by the app.
            }
        }
        return 0;
    }

    private static String uuid(Map<?, ?> row, String column) throws IOException {
        return parseUuid(string(row, column));
    }

    private static String parseUuid(String value) throws IOException {
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid chat participant ID.", exception);
        }
    }

    private static String string(Map<?, ?> row, String column) throws IOException {
        Object value = row.get(column);
        if (!(value instanceof String)) {
            throw new IOException("Missing chat data for " + column + ".");
        }
        return (String) value;
    }

    private static Map<?, ?> oneRow(List<Map<?, ?>> rows) throws IOException {
        if (rows.size() != 1) {
            throw new IOException("Expected one chat record.");
        }
        return rows.get(0);
    }

    private static List<Map<?, ?>> readRows(String json) throws IOException {
        final Object parsed;
        try {
            parsed = Json.parse(json);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid chat response.", exception);
        }
        if (!(parsed instanceof List)) {
            throw new IOException("Expected chat records.");
        }
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Object row : (List<?>) parsed) {
            if (!(row instanceof Map)) {
                throw new IOException("Invalid chat record.");
            }
            rows.add((Map<?, ?>) row);
        }
        return rows;
    }
}
