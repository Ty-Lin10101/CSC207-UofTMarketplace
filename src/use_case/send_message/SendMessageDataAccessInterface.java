package use_case.send_message;

import entity.Conversation;

/**
 * What sending a message needs from storage.
 *
 * @author Tony Lin
 */
public interface SendMessageDataAccessInterface {
    /**
     * Returns who is signed in.
     *
     * @return the username, or null
     */
    String getCurrentUsername();

    /**
     * Adds a message from the signed-in user.
     *
     * @param conversationId the conversation
     * @param body the trimmed message text
     * @throws IllegalArgumentException if the user isn't in the conversation
     * @throws use_case.DataAccessException if storage can't be reached
     */
    void sendMessage(long conversationId, String body);

    /**
     * Loads one of the signed-in user's conversations with all its messages.
     *
     * @param conversationId the conversation
     * @return the conversation, or null if it isn't available
     */
    Conversation getConversation(long conversationId);
}
