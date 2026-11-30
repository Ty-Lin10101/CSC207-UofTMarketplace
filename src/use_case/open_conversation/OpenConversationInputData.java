package use_case.open_conversation;

/**
 * Which chat to open: a new or existing chat about a listing, or a chat by its ID.
 *
 * @author Tony Lin
 */
public final class OpenConversationInputData {
    private final int listingId;
    private final long conversationId;
    private final boolean refresh;

    private OpenConversationInputData(int listingId, long conversationId, boolean refresh) {
        this.listingId = listingId;
        this.conversationId = conversationId;
        this.refresh = refresh;
    }

    /**
     * Opens the chat with a listing's seller, starting it if needed.
     *
     * @param listingId the listing
     * @return the input
     */
    public static OpenConversationInputData forListing(int listingId) {
        return new OpenConversationInputData(listingId, 0, false);
    }

    /**
     * Opens an existing chat.
     *
     * @param conversationId the conversation
     * @return the input
     */
    public static OpenConversationInputData forConversation(long conversationId) {
        return new OpenConversationInputData(0, conversationId, false);
    }

    /**
     * Reloads an open chat to pick up new messages, without changing screens.
     *
     * @param conversationId the conversation
     * @return the input
     */
    public static OpenConversationInputData refresh(long conversationId) {
        return new OpenConversationInputData(0, conversationId, true);
    }

    public int getListingId() {
        return listingId;
    }

    public long getConversationId() {
        return conversationId;
    }

    public boolean isRefresh() {
        return refresh;
    }
}
