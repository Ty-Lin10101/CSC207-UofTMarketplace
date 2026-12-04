package data_access.supabase;

import database.SupabaseTableOperations;
import org.junit.jupiter.api.Test;
import use_case.chat.ChatMessage;
import use_case.chat.Conversation;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SupabaseChatDataAccessTest {
    private static final String BUYER = "6e503f54-d16e-43ed-a623-4c86a3c6e809";
    private static final String SELLER = "bf33c629-dc32-49ca-b338-11ec8a12cbf6";
    private static final String OTHER = "68d2e6d5-a0a4-4bac-9a60-ef411a2058b4";
    private static final long THREAD_ID = 3_000_000_001L;

    @Test
    void buyerReopensTheSameThreadAndSellerCanReply() throws IOException {
        ChatTables tables = new ChatTables();
        SupabaseChatDataAccess buyer = chat(tables, BUYER, "buyer");
        SupabaseChatDataAccess seller = chat(tables, SELLER, "seller");

        Conversation thread = buyer.openListingConversation(42);
        assertEquals(THREAD_ID, thread.getId());
        assertEquals(42, thread.getListingId());
        assertEquals(THREAD_ID, buyer.openListingConversation(42).getId());
        assertEquals(1, tables.conversationInserts);
        assertEquals("Desk", thread.getListingTitle());
        assertEquals("seller", thread.getParticipant());
        buyer.sendMessage(THREAD_ID, "Still available?");

        Conversation sellerThread = seller.getInbox().get(0);
        assertEquals("buyer", sellerThread.getParticipant());
        assertEquals(THREAD_ID, sellerThread.getId());
        assertEquals(42, sellerThread.getListingId());
        assertFalse(seller.getRecentMessages(THREAD_ID).get(0).isSentByMe());
        assertTrue(seller.sendMessage(THREAD_ID, "Yes!").isSentByMe());

        List<ChatMessage> history = chat(tables, BUYER, "buyer").getRecentMessages(THREAD_ID);
        assertEquals(List.of("Still available?", "Yes!"), history.stream().map(ChatMessage::getBody)
                .collect(Collectors.toList()));
        assertTrue(history.get(0).isSentByMe());
        assertFalse(history.get(1).isSentByMe());
    }

    @Test
    void appliesTheMockServersParticipantRulesAndSkipsSelfMessaging() throws IOException {
        ChatTables tables = new ChatTables();
        assertNull(chat(tables, SELLER, "seller").openListingConversation(42));
        assertEquals(0, tables.conversationInserts);
        SupabaseChatDataAccess buyer = chat(tables, BUYER, "buyer");
        buyer.openListingConversation(42);
        buyer.sendMessage(THREAD_ID, "Private message");

        SupabaseChatDataAccess outsider = chat(tables, OTHER, "outsider");
        assertTrue(outsider.getInbox().isEmpty());
        assertTrue(outsider.getRecentMessages(THREAD_ID).isEmpty());
        assertThrows(IOException.class, () -> outsider.sendMessage(THREAD_ID, "Outsider"));
        assertEquals(1, tables.messages.size());
    }

    private static SupabaseChatDataAccess chat(ChatTables tables, String id, String username) {
        return new SupabaseChatDataAccess(tables, new MarketplaceSession(id, username, "token-" + username));
    }

    /** Stand-in for the shared tables, with participant checks and the same default response shape. */
    private static final class ChatTables implements SupabaseTableOperations {
        private static final Map<String, String> USERS = Map.of("token-buyer", BUYER,
                "token-seller", SELLER, "token-outsider", OTHER);
        private final List<Map<String, Object>> messages = new ArrayList<>();
        private Map<String, Object> conversation;
        private int conversationInserts;

        @Override
        public String select(String table, Map<String, String> query, String token) {
            String user = USERS.get(token);
            switch (table) {
                case "listings":
                    assertEquals("eq.42", query.get("id"));
                    return Json.write(List.of(Map.of("name", "Desk", "seller_id", SELLER)));
                case "conversations":
                    if (query.containsKey("buyer_id")) {
                        assertEquals("eq." + user, query.get("buyer_id"));
                    } else {
                        assertEquals("(buyer_id.eq." + user + ",seller_id.eq." + user + ")", query.get("or"));
                    }
                    return Json.write(participant(user) ? List.of(conversation) : List.of());
                case "messages":
                    assertEquals("eq." + THREAD_ID, query.get("conversation_id"));
                    return Json.write(participant(user) ? messages : List.of());
                case "profiles":
                    String id = query.get("id");
                    return Json.write(id.contains(SELLER) ? List.of(Map.of("id", SELLER, "username", "seller"))
                            : List.of(Map.of("id", BUYER, "username", "buyer")));
                default:
                    throw new AssertionError("Unexpected table " + table);
            }
        }

        @Override
        public String insert(String table, Map<String, ?> values, String token) throws IOException {
            String user = USERS.get(token);
            if ("conversations".equals(table)) {
                assertEquals(BUYER, user);
                assertEquals(BUYER, values.get("buyer_id"));
                assertEquals(SELLER, values.get("seller_id"));
                conversationInserts++;
                conversation = new HashMap<>(values);
                conversation.put("id", THREAD_ID);
                conversation.put("listings", Map.of("name", "Desk"));
                return Json.write(List.of(conversation));
            }
            assertEquals("messages", table);
            assertEquals(THREAD_ID, values.get("conversation_id"));
            if (!participant(user) || !user.equals(values.get("sender_id"))) {
                throw new IOException("Participant check failed");
            }
            Map<String, Object> message = new HashMap<>(values);
            message.put("created_at", "2026-12-04T00:00:00Z");
            messages.add(0, message);
            return Json.write(List.of(message));
        }

        private boolean participant(String user) {
            return conversation != null && (BUYER.equals(user) || SELLER.equals(user));
        }

        @Override
        public String update(String table, Map<String, ?> values, Map<String, String> filters, String token) {
            throw new AssertionError("Chat doesn't update rows");
        }

        @Override
        public String delete(String table, Map<String, String> filters, String token) {
            throw new AssertionError("Chat doesn't delete rows");
        }
    }
}
