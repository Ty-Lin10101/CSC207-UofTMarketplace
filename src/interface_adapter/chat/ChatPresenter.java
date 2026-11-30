package interface_adapter.chat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.shared.DisplayFormat;
import use_case.chat.ConversationData;
import use_case.chat.MessageData;
import use_case.open_conversation.OpenConversationOutputBoundary;
import use_case.send_message.SendMessageOutputBoundary;

/**
 * Shows chats and the result of sending messages.
 *
 * @author Tony Lin
 */
public class ChatPresenter implements OpenConversationOutputBoundary, SendMessageOutputBoundary {
    private final ChatViewModel viewModel;
    private final ViewManagerModel viewManagerModel;

    public ChatPresenter(ChatViewModel viewModel, ViewManagerModel viewManagerModel) {
        this.viewModel = viewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareConversationView(ConversationData conversation, boolean refresh) {
        if (refresh && conversation.getId() != viewModel.getConversationId()) {
            // The user has opened a different chat since this refresh was asked for.
            return;
        }
        show(conversation);
        if (!refresh) {
            viewManagerModel.setActiveView(ViewNames.CHAT);
        }
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.showError(errorMessage);
        viewManagerModel.setActiveView(ViewNames.CHAT);
    }

    @Override
    public void prepareSentView(ConversationData conversation) {
        show(conversation);
        viewModel.messageSent();
    }

    @Override
    public void prepareSendFailView(String errorMessage) {
        viewModel.sendFailed(errorMessage);
    }

    private void show(ConversationData conversation) {
        final LocalDateTime now = LocalDateTime.now();
        final List<ChatViewModel.Bubble> bubbles = new ArrayList<>();
        for (MessageData message : conversation.getMessages()) {
            bubbles.add(new ChatViewModel.Bubble(message.getId(), message.getBody(), message.isFromViewer(),
                    DisplayFormat.messageTime(message.getSentAt(), now)));
        }
        final String role;
        if (conversation.isViewerSeller()) {
            role = "You're selling";
        }
        else {
            role = "You're buying";
        }
        viewModel.showConversation(new ChatViewModel.Header(conversation.getId(), conversation.getListingId(),
                new String[] {conversation.getListingTitle(), conversation.getListingImage(),
                    conversation.getListingCategory()},
                conversation.getOtherName(), conversation.getOtherUsername(), role), bubbles);
    }
}
