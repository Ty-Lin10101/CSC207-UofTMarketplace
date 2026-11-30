package use_case.send_message;

/**
 * A message to send.
 *
 * @author Tony Lin
 */
public class SendMessageInputData {
    private final long conversationId;
    private final String body;

    /**
     * Creates the input.
     *
     * @param conversationId the conversation
     * @param body the text as typed
     */
    public SendMessageInputData(long conversationId, String body) {
        this.conversationId = conversationId;
        this.body = body;
    }

    public long getConversationId() {
        return conversationId;
    }

    public String getBody() {
        return body;
    }
}
