package interface_adapter.chat;

import use_case.chat.ChatMessage;
import use_case.chat.ChatOutputBoundary;
import use_case.chat.Conversation;

import java.util.List;

public final class ChatPresenter implements ChatOutputBoundary {
    private final ChatViewModel model;

    public ChatPresenter(ChatViewModel model) {
        this.model = model;
    }

    @Override
    public void showInbox(List<Conversation> conversations) {
        model.inbox = List.copyOf(conversations);
    }

    @Override
    public void showConversation(Conversation conversation) {
        model.conversation = conversation;
    }

    @Override
    public void showMessages(List<ChatMessage> messages) {
        model.messages = List.copyOf(messages);
    }

    @Override
    public void showSentMessage(ChatMessage message) {
        model.sentMessage = message;
    }

    @Override
    public void showError(String message) {
        model.error = message;
    }
}
