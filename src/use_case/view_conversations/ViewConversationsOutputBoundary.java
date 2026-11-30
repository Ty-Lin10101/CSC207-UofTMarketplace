package use_case.view_conversations;

import java.util.List;

import use_case.chat.ConversationData;

/**
 * Shows the inbox.
 *
 * @author Tony Lin
 */
public interface ViewConversationsOutputBoundary {
    /**
     * Shows the conversations.
     *
     * @param conversations the conversations, most recent first
     */
    void prepareSuccessView(List<ConversationData> conversations);

    /**
     * Shows why the inbox couldn't load.
     *
     * @param errorMessage the message
     */
    void prepareFailView(String errorMessage);
}
