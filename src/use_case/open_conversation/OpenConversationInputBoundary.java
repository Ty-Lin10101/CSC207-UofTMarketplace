package use_case.open_conversation;

/**
 * Opens a chat.
 *
 * @author Tony Lin
 */
public interface OpenConversationInputBoundary {
    /**
     * Opens or refreshes a chat.
     *
     * @param inputData which chat
     */
    void execute(OpenConversationInputData inputData);
}
