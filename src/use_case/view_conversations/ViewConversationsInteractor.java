package use_case.view_conversations;

import java.util.ArrayList;
import java.util.List;

import entity.Conversation;
import use_case.DataAccessException;
import use_case.chat.ConversationData;

/**
 * Lists the signed-in user's chats.
 *
 * @author Tony Lin
 */
public class ViewConversationsInteractor implements ViewConversationsInputBoundary {
    private final ViewConversationsDataAccessInterface dataAccess;
    private final ViewConversationsOutputBoundary presenter;

    public ViewConversationsInteractor(ViewConversationsDataAccessInterface dataAccess,
                                       ViewConversationsOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        try {
            final String username = dataAccess.getCurrentUsername();
            if (username == null) {
                presenter.prepareFailView("Log in to see your messages.");
                return;
            }
            final List<ConversationData> conversations = new ArrayList<>();
            for (Conversation conversation : dataAccess.getConversations()) {
                conversations.add(ConversationData.from(conversation, username));
            }
            presenter.prepareSuccessView(conversations);
        }
        catch (DataAccessException exception) {
            presenter.prepareFailView(DataAccessException.USER_MESSAGE);
        }
    }
}
