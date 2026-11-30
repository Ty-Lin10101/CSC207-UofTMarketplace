package use_case.open_conversation;

import entity.Conversation;

/**
 * What opening a chat needs from storage.
 *
 * @author Tony Lin
 */
public interface OpenConversationDataAccessInterface {
    /**
     * Returns who is signed in.
     *
     * @return the username, or null
     */
    String getCurrentUsername();

    /**
     * Finds or creates the signed-in buyer's conversation with a listing's seller.
     *
     * @param listingId the listing
     * @return the conversation's ID
     * @throws IllegalArgumentException if the listing is missing or belongs to the signed-in user
     * @throws use_case.DataAccessException if storage can't be reached
     */
    long startConversation(int listingId);

    /**
     * Loads one of the signed-in user's conversations with all its messages.
     *
     * @param conversationId the conversation
     * @return the conversation, or null if it doesn't exist or the user isn't in it
     * @throws use_case.DataAccessException if storage can't be reached
     */
    Conversation getConversation(long conversationId);
}
