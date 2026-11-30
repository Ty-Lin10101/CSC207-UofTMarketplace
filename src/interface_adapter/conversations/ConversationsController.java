package interface_adapter.conversations;

import use_case.view_conversations.ViewConversationsInputBoundary;

/**
 * Opens the Messages inbox.
 *
 * @author Tony Lin
 */
public class ConversationsController {
    private final ViewConversationsInputBoundary interactor;

    public ConversationsController(ViewConversationsInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Loads and shows the inbox. */
    public void execute() {
        interactor.execute();
    }
}
