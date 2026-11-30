package use_case.send_message;

/**
 * Sends a chat message.
 *
 * @author Tony Lin
 */
public interface SendMessageInputBoundary {
    /**
     * Sends a message.
     *
     * @param inputData the conversation and text
     */
    void execute(SendMessageInputData inputData);
}
