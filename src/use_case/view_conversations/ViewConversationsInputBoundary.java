package use_case.view_conversations;

/**
 * Opens the inbox.
 *
 * @author Tony Lin
 */
public interface ViewConversationsInputBoundary {
    /** Lists the signed-in user's conversations. */
    void execute();
}
