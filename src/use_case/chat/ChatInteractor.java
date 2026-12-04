package use_case.chat;

import java.io.IOException;

public final class ChatInteractor implements ChatInputBoundary {
    private static final int MESSAGE_LIMIT = 2000;

    private final ChatDataAccess dataAccess;
    private final ChatOutputBoundary presenter;

    public ChatInteractor(ChatDataAccess dataAccess, ChatOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void loadInbox() {
        try {
            presenter.showInbox(dataAccess.getInbox());
        } catch (IOException exception) {
            presenter.showError("Couldn't load your inbox. Try refreshing.");
        }
    }

    @Override
    public void openListing(int listingId) {
        try {
            Conversation conversation = dataAccess.openListingConversation(listingId);
            if (conversation == null) {
                presenter.showError("This seller conversation is unavailable.");
            } else {
                presenter.showConversation(conversation);
            }
        } catch (IOException exception) {
            presenter.showError("Couldn't open the seller conversation. Try refreshing.");
        }
    }

    @Override
    public void loadMessages(long conversationId) {
        try {
            presenter.showMessages(dataAccess.getRecentMessages(conversationId));
        } catch (IOException exception) {
            presenter.showError("Couldn't refresh the conversation. Try again.");
        }
    }

    @Override
    public void send(long conversationId, String body) {
        String message = body == null ? "" : body.strip();
        if (message.isEmpty() || message.length() > MESSAGE_LIMIT) {
            presenter.showError("Enter a message between 1 and " + MESSAGE_LIMIT + " characters.");
            return;
        }
        try {
            presenter.showSentMessage(dataAccess.sendMessage(conversationId, message));
        } catch (IOException exception) {
            presenter.showError("Couldn't confirm your message. Refresh before sending it again.");
        }
    }
}
