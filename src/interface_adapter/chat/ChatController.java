package interface_adapter.chat;

import use_case.open_conversation.OpenConversationInputBoundary;
import use_case.open_conversation.OpenConversationInputData;
import use_case.send_message.SendMessageInputBoundary;
import use_case.send_message.SendMessageInputData;

/**
 * Turns chat screen actions into use case calls.
 *
 * @author Tony Lin
 */
public class ChatController {
    private final OpenConversationInputBoundary openConversation;
    private final SendMessageInputBoundary sendMessage;

    public ChatController(OpenConversationInputBoundary openConversation, SendMessageInputBoundary sendMessage) {
        this.openConversation = openConversation;
        this.sendMessage = sendMessage;
    }

    /**
     * Opens the chat with a listing's seller.
     *
     * @param listingId the listing
     */
    public void messageSeller(int listingId) {
        openConversation.execute(OpenConversationInputData.forListing(listingId));
    }

    /**
     * Opens an existing chat.
     *
     * @param conversationId the conversation
     */
    public void open(long conversationId) {
        openConversation.execute(OpenConversationInputData.forConversation(conversationId));
    }

    /**
     * Checks an open chat for new messages.
     *
     * @param conversationId the conversation
     */
    public void refresh(long conversationId) {
        openConversation.execute(OpenConversationInputData.refresh(conversationId));
    }

    /**
     * Sends a message.
     *
     * @param conversationId the conversation
     * @param text the message as typed
     */
    public void send(long conversationId, String text) {
        sendMessage.execute(new SendMessageInputData(conversationId, text));
    }
}
