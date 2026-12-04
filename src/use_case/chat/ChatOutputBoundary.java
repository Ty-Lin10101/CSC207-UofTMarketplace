package use_case.chat;

import java.util.List;

public interface ChatOutputBoundary {
    void showInbox(List<Conversation> conversations);

    void showConversation(Conversation conversation);

    void showMessages(List<ChatMessage> messages);

    void showSentMessage(ChatMessage message);

    void showError(String message);
}
