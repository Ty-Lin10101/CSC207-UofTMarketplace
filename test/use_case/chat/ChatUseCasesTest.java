package use_case.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import data_access.InMemoryMarketplaceDataAccessObject;
import entity.Conversation;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.DataAccessException;
import use_case.open_conversation.OpenConversationDataAccessInterface;
import use_case.open_conversation.OpenConversationInputData;
import use_case.open_conversation.OpenConversationInteractor;
import use_case.open_conversation.OpenConversationOutputBoundary;
import use_case.send_message.SendMessageDataAccessInterface;
import use_case.send_message.SendMessageInputData;
import use_case.send_message.SendMessageInteractor;
import use_case.send_message.SendMessageOutputBoundary;
import use_case.view_conversations.ViewConversationsInteractor;
import use_case.view_conversations.ViewConversationsOutputBoundary;

/**
 * Tests for chat: opening, sending and the inbox.
 *
 * @author Tony Lin
 */
class ChatUseCasesTest {
    private InMemoryMarketplaceDataAccessObject store;
    private int lampId;
    private int deskId;
    private Recorder presenter;

    @BeforeEach
    void setUp() throws IOException {
        store = new InMemoryMarketplaceDataAccessObject();
        final User maya = new UserBuilder().username("maya").firstName("Maya").lastName("Chen").build();
        final User tony = new UserBuilder().username("tony").firstName("Tony").lastName("Lin").build();
        store.save(maya);
        store.save(tony);
        store.save(new UserBuilder().username("sofia").build());
        final entity.Listing lamp = new ListingBuilder().name("Desk lamp").categories(List.of("Home"))
                .imageGallery(List.of("lamp.png")).seller(maya).build();
        final entity.Listing desk = new ListingBuilder().name("Desk").seller(tony).build();
        store.saveListing(lamp);
        store.saveListing(desk);
        lampId = lamp.getId();
        deskId = desk.getId();
        presenter = new Recorder();
    }

    private void signIn(String username) {
        store.setCurrentUsername(username);
    }

    private OpenConversationInteractor opener() {
        return new OpenConversationInteractor(store, presenter);
    }

    private SendMessageInteractor sender() {
        return new SendMessageInteractor(store, presenter);
    }

    @Test
    void buyerCanMessageASellerAndBothSeeTheChat() {
        signIn("tony");
        opener().execute(OpenConversationInputData.forListing(lampId));
        final ConversationData chat = presenter.conversation;
        assertEquals("Desk lamp", chat.getListingTitle());
        assertEquals("lamp.png", chat.getListingImage());
        assertEquals("Home", chat.getListingCategory());
        assertEquals("Maya Chen", chat.getOtherName());
        assertEquals("maya", chat.getOtherUsername());
        assertFalse(chat.isViewerSeller());
        assertTrue(chat.getMessages().isEmpty());
        assertNull(chat.getLastMessage());
        assertFalse(presenter.refresh);

        sender().execute(new SendMessageInputData(chat.getId(), "  Is this still available?  "));
        assertNull(presenter.sendError);
        assertEquals(1, presenter.sent.getMessages().size());
        assertEquals("Is this still available?", presenter.sent.getMessages().get(0).getBody());
        assertTrue(presenter.sent.getMessages().get(0).isFromViewer());

        signIn("maya");
        opener().execute(OpenConversationInputData.forConversation(chat.getId()));
        assertTrue(presenter.conversation.isViewerSeller());
        assertEquals("Tony Lin", presenter.conversation.getOtherName());
        assertFalse(presenter.conversation.getMessages().get(0).isFromViewer());
        sender().execute(new SendMessageInputData(chat.getId(), "Yes!"));

        signIn("tony");
        opener().execute(OpenConversationInputData.refresh(chat.getId()));
        assertTrue(presenter.refresh);
        assertEquals(2, presenter.conversation.getMessages().size());
        assertEquals(chat.getId(), presenter.conversation.getId());
    }

    @Test
    void messagingTheSameSellerAgainReusesTheChat() {
        signIn("tony");
        opener().execute(OpenConversationInputData.forListing(lampId));
        final long first = presenter.conversation.getId();
        opener().execute(OpenConversationInputData.forListing(lampId));
        assertEquals(first, presenter.conversation.getId());
    }

    @Test
    void cannotMessageYourselfOrAMissingListing() {
        signIn("tony");
        opener().execute(OpenConversationInputData.forListing(deskId));
        assertEquals("This is your own listing.", presenter.error);
        opener().execute(OpenConversationInputData.forListing(999));
        assertEquals("This listing is no longer available.", presenter.error);
    }

    @Test
    void signedOutUsersAndOutsidersAreTurnedAway() {
        opener().execute(OpenConversationInputData.forListing(lampId));
        assertEquals("Log in to send messages.", presenter.error);
        sender().execute(new SendMessageInputData(1, "hi"));
        assertEquals("Log in to send messages.", presenter.sendError);

        signIn("tony");
        opener().execute(OpenConversationInputData.forListing(lampId));
        final long chat = presenter.conversation.getId();
        signIn("sofia");
        opener().execute(OpenConversationInputData.forConversation(chat));
        assertEquals("This conversation is no longer available.", presenter.error);
        sender().execute(new SendMessageInputData(chat, "let me in"));
        assertEquals("This conversation is no longer available.", presenter.sendError);
    }

    @Test
    void blankAndOverlongMessagesAreRejected() {
        signIn("tony");
        sender().execute(new SendMessageInputData(1, "   "));
        assertEquals("Type a message first.", presenter.sendError);
        sender().execute(new SendMessageInputData(1, null));
        assertEquals("Type a message first.", presenter.sendError);
        sender().execute(new SendMessageInputData(1, "x".repeat(entity.Message.MAX_LENGTH + 1)));
        assertTrue(presenter.sendError.startsWith("Messages can be at most"));
    }

    @Test
    void inboxListsChatsNewestFirstWithTheLatestMessage() {
        signIn("tony");
        opener().execute(OpenConversationInputData.forListing(lampId));
        final long lampChat = presenter.conversation.getId();
        store.addSampleMessage(lampChat, "maya", "Older", LocalDateTime.now().minusHours(2));
        signIn("sofia");
        opener().execute(OpenConversationInputData.forListing(deskId));
        final long deskChat = presenter.conversation.getId();
        store.addSampleMessage(deskChat, "sofia", "Is the desk sturdy?", LocalDateTime.now().minusMinutes(5));

        signIn("tony");
        final List<ConversationData>[] inbox = new List[1];
        new ViewConversationsInteractor(store, new ViewConversationsOutputBoundary() {
            @Override
            public void prepareSuccessView(List<ConversationData> conversations) {
                inbox[0] = conversations;
            }

            @Override
            public void prepareFailView(String errorMessage) {
                presenter.error = errorMessage;
            }
        }).execute();
        assertEquals(2, inbox[0].size());
        assertEquals(deskChat, inbox[0].get(0).getId());
        assertTrue(inbox[0].get(0).isViewerSeller());
        assertEquals("Is the desk sturdy?", inbox[0].get(0).getLastMessage().getBody());
        assertEquals("Older", inbox[0].get(1).getLastMessage().getBody());
        assertEquals(1, inbox[0].get(1).getMessages().size());
    }

    @Test
    void inboxNeedsASignedInUserAndReportsStorageFailures() {
        final String[] error = new String[1];
        final ViewConversationsOutputBoundary output = new ViewConversationsOutputBoundary() {
            @Override
            public void prepareSuccessView(List<ConversationData> conversations) {
                error[0] = null;
            }

            @Override
            public void prepareFailView(String errorMessage) {
                error[0] = errorMessage;
            }
        };
        new ViewConversationsInteractor(store, output).execute();
        assertEquals("Log in to see your messages.", error[0]);
        new ViewConversationsInteractor(new use_case.view_conversations.ViewConversationsDataAccessInterface() {
            @Override
            public String getCurrentUsername() {
                return "tony";
            }

            @Override
            public List<Conversation> getConversations() {
                throw new DataAccessException("offline", null);
            }
        }, output).execute();
        assertEquals(DataAccessException.USER_MESSAGE, error[0]);
    }

    @Test
    void storageFailuresShowAMessageExceptDuringQuietRefreshes() {
        final OpenConversationDataAccessInterface offline = new OpenConversationDataAccessInterface() {
            @Override
            public String getCurrentUsername() {
                return "tony";
            }

            @Override
            public long startConversation(int listingId) {
                throw new DataAccessException("offline", null);
            }

            @Override
            public Conversation getConversation(long conversationId) {
                throw new DataAccessException("offline", null);
            }
        };
        new OpenConversationInteractor(offline, presenter).execute(OpenConversationInputData.forListing(1));
        assertEquals(DataAccessException.USER_MESSAGE, presenter.error);
        presenter.error = null;
        new OpenConversationInteractor(offline, presenter).execute(OpenConversationInputData.refresh(1));
        assertNull(presenter.error);

        final SendMessageDataAccessInterface sendOffline = new SendMessageDataAccessInterface() {
            @Override
            public String getCurrentUsername() {
                return "tony";
            }

            @Override
            public void sendMessage(long conversationId, String body) {
                throw new DataAccessException("offline", null);
            }

            @Override
            public Conversation getConversation(long conversationId) {
                return null;
            }
        };
        new SendMessageInteractor(sendOffline, presenter).execute(new SendMessageInputData(1, "hi"));
        assertEquals(DataAccessException.USER_MESSAGE, presenter.sendError);
    }

    /** Records what the chat use cases presented. */
    private static final class Recorder implements OpenConversationOutputBoundary, SendMessageOutputBoundary {
        private ConversationData conversation;
        private ConversationData sent;
        private boolean refresh;
        private String error;
        private String sendError;

        @Override
        public void prepareConversationView(ConversationData data, boolean isRefresh) {
            conversation = data;
            refresh = isRefresh;
            error = null;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }

        @Override
        public void prepareSentView(ConversationData data) {
            sent = data;
            sendError = null;
        }

        @Override
        public void prepareSendFailView(String errorMessage) {
            sendError = errorMessage;
        }
    }
}
