package use_case.open_conversation;

import entity.Conversation;
import use_case.DataAccessException;
import use_case.chat.ConversationData;

/**
 * Opens a chat between a buyer and a seller about a listing.
 *
 * @author Tony Lin
 */
public class OpenConversationInteractor implements OpenConversationInputBoundary {
    private final OpenConversationDataAccessInterface dataAccess;
    private final OpenConversationOutputBoundary presenter;

    public OpenConversationInteractor(OpenConversationDataAccessInterface dataAccess,
                                      OpenConversationOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(OpenConversationInputData inputData) {
        try {
            run(inputData);
        }
        catch (DataAccessException exception) {
            if (!inputData.isRefresh()) {
                presenter.prepareFailView(DataAccessException.USER_MESSAGE);
            }
        }
    }

    private void run(OpenConversationInputData inputData) {
        final String username = dataAccess.getCurrentUsername();
        if (username == null) {
            presenter.prepareFailView("Log in to send messages.");
            return;
        }
        long conversationId = inputData.getConversationId();
        if (inputData.getListingId() > 0) {
            try {
                conversationId = dataAccess.startConversation(inputData.getListingId());
            }
            catch (IllegalArgumentException exception) {
                presenter.prepareFailView(exception.getMessage());
                return;
            }
        }
        final Conversation conversation = dataAccess.getConversation(conversationId);
        if (conversation == null) {
            presenter.prepareFailView("This conversation is no longer available.");
            return;
        }
        presenter.prepareConversationView(ConversationData.from(conversation, username), inputData.isRefresh());
    }
}
