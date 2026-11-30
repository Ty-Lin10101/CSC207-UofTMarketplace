package use_case.send_message;

import use_case.chat.ConversationData;

/**
 * Shows the result of sending a message.
 *
 * @author Tony Lin
 */
public interface SendMessageOutputBoundary {
    /**
     * Shows the chat with the new message.
     *
     * @param conversation the updated chat
     */
    void prepareSentView(ConversationData conversation);

    /**
     * Shows why the message wasn't sent. The draft should be kept.
     *
     * @param errorMessage the message
     */
    void prepareSendFailView(String errorMessage);
}
