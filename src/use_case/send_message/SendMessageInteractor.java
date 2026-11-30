package use_case.send_message;

import entity.Conversation;
import entity.Message;
import use_case.DataAccessException;
import use_case.chat.ConversationData;

/**
 * Sends a chat message from the signed-in user.
 *
 * @author Tony Lin
 */
public class SendMessageInteractor implements SendMessageInputBoundary {
    private final SendMessageDataAccessInterface dataAccess;
    private final SendMessageOutputBoundary presenter;

    public SendMessageInteractor(SendMessageDataAccessInterface dataAccess, SendMessageOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(SendMessageInputData inputData) {
        String body = "";
        if (inputData.getBody() != null) {
            body = inputData.getBody().trim();
        }
        if (body.isEmpty()) {
            presenter.prepareSendFailView("Type a message first.");
            return;
        }
        if (body.length() > Message.MAX_LENGTH) {
            presenter.prepareSendFailView("Messages can be at most " + Message.MAX_LENGTH + " characters.");
            return;
        }
        try {
            final String username = dataAccess.getCurrentUsername();
            if (username == null) {
                presenter.prepareSendFailView("Log in to send messages.");
                return;
            }
            dataAccess.sendMessage(inputData.getConversationId(), body);
            final Conversation conversation = dataAccess.getConversation(inputData.getConversationId());
            if (conversation == null) {
                presenter.prepareSendFailView("This conversation is no longer available.");
                return;
            }
            presenter.prepareSentView(ConversationData.from(conversation, username));
        }
        catch (IllegalArgumentException exception) {
            presenter.prepareSendFailView(exception.getMessage());
        }
        catch (DataAccessException exception) {
            presenter.prepareSendFailView(DataAccessException.USER_MESSAGE);
        }
    }
}
