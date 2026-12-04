package interface_adapter.chat;

import use_case.chat.ChatMessage;
import use_case.chat.Conversation;

import java.util.List;

public final class ChatViewModel {
    List<Conversation> inbox = List.of();
    Conversation conversation;
    List<ChatMessage> messages = List.of();
    ChatMessage sentMessage;
    String error;

    public List<Conversation> getInbox() {
        return inbox;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public ChatMessage getSentMessage() {
        return sentMessage;
    }

    public String getError() {
        return error;
    }

    public void clearError() {
        error = null;
    }
}
