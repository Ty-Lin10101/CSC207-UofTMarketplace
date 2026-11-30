package use_case.view_conversations;

import java.util.List;

import entity.Conversation;

/**
 * What the inbox needs from storage.
 *
 * @author Tony Lin
 */
public interface ViewConversationsDataAccessInterface {
    /**
     * Returns who is signed in.
     *
     * @return the username, or null
     */
    String getCurrentUsername();

    /**
     * Lists the signed-in user's conversations, most recent first. Each needs only its latest message.
     *
     * @return the conversations
     * @throws use_case.DataAccessException if storage can't be reached
     */
    List<Conversation> getConversations();
}
