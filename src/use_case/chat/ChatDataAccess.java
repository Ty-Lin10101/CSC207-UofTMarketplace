package use_case.chat;

import java.io.IOException;
import java.util.List;

public interface ChatDataAccess {
    List<Conversation> getInbox() throws IOException;

    Conversation openListingConversation(int listingId) throws IOException;

    List<ChatMessage> getRecentMessages(long conversationId) throws IOException;

    ChatMessage sendMessage(long conversationId, String body) throws IOException;
}
