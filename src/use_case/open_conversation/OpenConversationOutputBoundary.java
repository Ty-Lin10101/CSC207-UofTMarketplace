package use_case.open_conversation;

import use_case.chat.ConversationData;

/**
 * Shows a chat.
 *
 * @author Tony Lin
 */
public interface OpenConversationOutputBoundary {
    /**
     * Shows the chat.
     *
     * @param conversation the chat and its messages
     * @param refresh true if this only updates a chat that's already showing
     */
    void prepareConversationView(ConversationData conversation, boolean refresh);

    /**
     * Shows why the chat couldn't open.
     *
     * @param errorMessage the message
     */
    void prepareFailView(String errorMessage);
}
