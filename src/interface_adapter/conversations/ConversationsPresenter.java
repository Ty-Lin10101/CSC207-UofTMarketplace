package interface_adapter.conversations;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.shared.DisplayFormat;
import use_case.chat.ConversationData;
import use_case.chat.MessageData;
import use_case.view_conversations.ViewConversationsOutputBoundary;

/**
 * Shows the Messages inbox.
 *
 * @author Tony Lin
 */
public class ConversationsPresenter implements ViewConversationsOutputBoundary {
    private final ConversationsViewModel viewModel;
    private final ViewManagerModel viewManagerModel;

    public ConversationsPresenter(ConversationsViewModel viewModel, ViewManagerModel viewManagerModel) {
        this.viewModel = viewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(List<ConversationData> conversations) {
        final LocalDateTime now = LocalDateTime.now();
        final List<ConversationsViewModel.Row> rows = new ArrayList<>();
        for (ConversationData conversation : conversations) {
            final MessageData last = conversation.getLastMessage();
            String preview = "No messages yet";
            if (last != null) {
                preview = last.getBody();
                if (last.isFromViewer()) {
                    preview = "You: " + preview;
                }
            }
            rows.add(new ConversationsViewModel.Row(conversation.getId(), conversation.getOtherName(),
                    conversation.getListingTitle(), preview,
                    DisplayFormat.timeAgo(conversation.getLastActivity(), now),
                    conversation.getListingImage(), conversation.getListingCategory()));
        }
        viewModel.showRows(rows);
        viewManagerModel.setActiveView(ViewNames.MESSAGES);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.showError(errorMessage);
        viewManagerModel.setActiveView(ViewNames.MESSAGES);
    }
}
