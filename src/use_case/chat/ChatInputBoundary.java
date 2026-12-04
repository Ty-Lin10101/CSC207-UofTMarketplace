package use_case.chat;

public interface ChatInputBoundary {
    void loadInbox();

    void openListing(int listingId);

    void loadMessages(long conversationId);

    void send(long conversationId, String body);
}
