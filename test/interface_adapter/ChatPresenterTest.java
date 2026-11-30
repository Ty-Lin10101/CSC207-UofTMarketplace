package interface_adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;
import interface_adapter.chat.ChatController;
import interface_adapter.chat.ChatPresenter;
import interface_adapter.chat.ChatViewModel;
import interface_adapter.conversations.ConversationsController;
import interface_adapter.conversations.ConversationsPresenter;
import interface_adapter.conversations.ConversationsViewModel;
import interface_adapter.shared.DisplayFormat;
import org.junit.jupiter.api.Test;
import use_case.open_conversation.OpenConversationInteractor;
import use_case.send_message.SendMessageInputData;
import use_case.send_message.SendMessageInteractor;
import use_case.view_conversations.ViewConversationsInteractor;

/**
 * Tests for the chat presenters and controllers.
 *
 * @author Tony Lin
 */
class ChatPresenterTest {
    @Test
    void chatScreenShowsBubblesAndSwitchesScreens() throws IOException {
        final InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject();
        final User maya = new UserBuilder().username("maya").firstName("Maya").build();
        store.save(maya);
        store.save(new UserBuilder().username("tony").build());
        final entity.Listing lamp = new ListingBuilder().name("Lamp").seller(maya).build();
        store.saveListing(lamp);
        store.setCurrentUsername("tony");

        final ViewManagerModel views = new ViewManagerModel();
        final ChatViewModel chat = new ChatViewModel();
        final ChatPresenter presenter = new ChatPresenter(chat, views);
        final List<String> events = new ArrayList<>();
        chat.addPropertyChangeListener(event -> events.add(event.getPropertyName()));
        final ChatController controller = new ChatController(new OpenConversationInteractor(store, presenter),
                new SendMessageInteractor(store, presenter));

        controller.messageSeller(lamp.getId());
        assertEquals(ViewNames.CHAT, views.getActiveView());
        assertEquals("Lamp", chat.getListingTitle());
        assertEquals("Maya", chat.getOtherName());
        assertEquals("You're buying", chat.getRoleText());
        assertTrue(chat.getMessages().isEmpty());

        controller.send(chat.getConversationId(), "Hi there");
        assertEquals(1, chat.getMessages().size());
        assertTrue(chat.getMessages().get(0).isMine());
        assertEquals("Hi there", chat.getMessages().get(0).getText());
        assertFalse(chat.getMessages().get(0).getTimeText().isEmpty());
        assertTrue(events.contains(ChatViewModel.SENT));

        controller.send(chat.getConversationId(), " ");
        assertEquals("Type a message first.", chat.getSendError());
        assertTrue(events.contains(ChatViewModel.SEND_FAILED));

        views.setActiveView(ViewNames.BROWSE);
        controller.refresh(chat.getConversationId());
        assertEquals(ViewNames.BROWSE, views.getActiveView());
        controller.open(chat.getConversationId());
        assertEquals(ViewNames.CHAT, views.getActiveView());

        final long shown = chat.getConversationId();
        presenter.prepareConversationView(use_case.chat.ConversationData.from(
                new entity.Conversation(shown + 1, lamp, maya, false, List.of(), LocalDateTime.now()), "tony"), true);
        assertEquals(shown, chat.getConversationId());

        controller.messageSeller(999);
        assertEquals("This listing is no longer available.", chat.getErrorMessage());
        assertEquals(0, chat.getConversationId());
    }

    @Test
    void inboxRowsPreviewTheLatestMessage() throws IOException {
        final InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject();
        final User maya = new UserBuilder().username("maya").firstName("Maya").lastName("Chen").build();
        store.save(maya);
        store.save(new UserBuilder().username("tony").build());
        final entity.Listing lamp = new ListingBuilder().name("Lamp").seller(maya).build();
        final entity.Listing desk = new ListingBuilder().name("Desk").seller(maya).build();
        store.saveListing(lamp);
        store.saveListing(desk);
        store.setCurrentUsername("tony");
        final long lampChat = store.startConversation(lamp.getId());
        store.startConversation(desk.getId());
        new SendMessageInteractor(store, new ChatPresenter(new ChatViewModel(), new ViewManagerModel()))
                .execute(new SendMessageInputData(lampChat, "Still for sale?"));

        final ViewManagerModel views = new ViewManagerModel();
        final ConversationsViewModel inbox = new ConversationsViewModel();
        new ConversationsController(new ViewConversationsInteractor(store,
                new ConversationsPresenter(inbox, views))).execute();
        assertEquals(ViewNames.MESSAGES, views.getActiveView());
        assertEquals(2, inbox.getRows().size());
        assertEquals("You: Still for sale?", inbox.getRows().get(0).getPreview());
        assertEquals("Maya Chen", inbox.getRows().get(0).getOtherName());
        assertEquals("Just now", inbox.getRows().get(0).getTimeText());
        assertEquals("No messages yet", inbox.getRows().get(1).getPreview());

        store.setCurrentUsername(null);
        new ConversationsController(new ViewConversationsInteractor(store,
                new ConversationsPresenter(inbox, views))).execute();
        assertEquals("Log in to see your messages.", inbox.getErrorMessage());
        assertTrue(inbox.getRows().isEmpty());
    }

    @Test
    void messageTimesShowTheClockTodayAndTheDateOtherwise() {
        final LocalDateTime now = LocalDateTime.of(2026, 11, 30, 15, 0);
        final String today = DisplayFormat.messageTime(LocalDateTime.of(2026, 11, 30, 14, 5), now);
        assertTrue(today.startsWith("2:05"));
        final String earlier = DisplayFormat.messageTime(LocalDateTime.of(2026, 11, 28, 9, 30), now);
        assertTrue(earlier.startsWith("Nov 28, 9:30"));
        assertEquals("", DisplayFormat.messageTime(null, now));
    }
}
