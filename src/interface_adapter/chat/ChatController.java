package interface_adapter.chat;

import use_case.chat.ChatInputBoundary;

public final class ChatController {
    private final ChatInputBoundary chat;

    public ChatController(ChatInputBoundary chat) {
        this.chat = chat;
    }

    public void loadInbox() {
        chat.loadInbox();
    }

    public void openListing(int listingId) {
        chat.openListing(listingId);
    }

    public void loadMessages(long conversationId) {
        chat.loadMessages(conversationId);
    }

    public void send(long conversationId, String body) {
        chat.send(conversationId, body);
    }
}
