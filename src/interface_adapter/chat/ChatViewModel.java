package interface_adapter.chat;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the chat screen shows, already formatted.
 *
 * @author Tony Lin
 */
public class ChatViewModel {
    /** The chat or its messages changed. */
    public static final String CONVERSATION = "conversation";
    /** A message was sent, so the draft can be cleared. */
    public static final String SENT = "sent";
    /** A message wasn't sent; the error is in {@link #getSendError()}. */
    public static final String SEND_FAILED = "sendFailed";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private long conversationId;
    private int listingId;
    private String listingTitle = "";
    private String listingImage;
    private String listingCategory = "";
    private String otherName = "";
    private String otherUsername = "";
    private String roleText = "";
    private List<Bubble> messages = new ArrayList<>();
    private String errorMessage;
    private String sendError;

    /**
     * Shows a chat.
     *
     * @param header the chat's details
     * @param bubbles its messages, oldest first
     */
    public void showConversation(Header header, List<Bubble> bubbles) {
        this.conversationId = header.conversationId;
        this.listingId = header.listingId;
        this.listingTitle = header.listingTitle;
        this.listingImage = header.listingImage;
        this.listingCategory = header.listingCategory;
        this.otherName = header.otherName;
        this.otherUsername = header.otherUsername;
        this.roleText = header.roleText;
        this.messages = new ArrayList<>(bubbles);
        this.errorMessage = null;
        support.firePropertyChange(CONVERSATION, null, this);
    }

    /**
     * Shows that the chat couldn't be opened.
     *
     * @param message why
     */
    public void showError(String message) {
        this.conversationId = 0;
        this.messages = new ArrayList<>();
        this.errorMessage = message;
        support.firePropertyChange(CONVERSATION, null, this);
    }

    /** Tells the view the message was sent. */
    public void messageSent() {
        this.sendError = null;
        support.firePropertyChange(SENT, null, this);
    }

    /**
     * Tells the view a message wasn't sent.
     *
     * @param message why
     */
    public void sendFailed(String message) {
        this.sendError = message;
        support.firePropertyChange(SEND_FAILED, null, this);
    }

    /**
     * Listens for changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public long getConversationId() {
        return conversationId;
    }

    public int getListingId() {
        return listingId;
    }

    public String getListingTitle() {
        return listingTitle;
    }

    public String getListingImage() {
        return listingImage;
    }

    public String getListingCategory() {
        return listingCategory;
    }

    public String getOtherName() {
        return otherName;
    }

    public String getOtherUsername() {
        return otherUsername;
    }

    public String getRoleText() {
        return roleText;
    }

    public List<Bubble> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getSendError() {
        return sendError;
    }

    /** The chat's details, grouped so the presenter can set them at once. */
    public static final class Header {
        private final long conversationId;
        private final int listingId;
        private final String listingTitle;
        private final String listingImage;
        private final String listingCategory;
        private final String otherName;
        private final String otherUsername;
        private final String roleText;

        /**
         * Creates the header.
         *
         * @param conversationId the conversation
         * @param listingId the listing it's about
         * @param listing the listing's title, photo and category
         * @param otherName the other person's name
         * @param otherUsername the other person's username
         * @param roleText such as "You're buying"
         */
        public Header(long conversationId, int listingId, String[] listing, String otherName,
                      String otherUsername, String roleText) {
            this.conversationId = conversationId;
            this.listingId = listingId;
            this.listingTitle = listing[0];
            this.listingImage = listing[1];
            this.listingCategory = listing[2];
            this.otherName = otherName;
            this.otherUsername = otherUsername;
            this.roleText = roleText;
        }
    }

    /** One message bubble. */
    public static final class Bubble {
        private final long id;
        private final String text;
        private final boolean mine;
        private final String timeText;

        /**
         * Creates a bubble.
         *
         * @param id the message ID
         * @param text the message
         * @param mine whether the viewer sent it
         * @param timeText when it was sent, formatted
         */
        public Bubble(long id, String text, boolean mine, String timeText) {
            this.id = id;
            this.text = text;
            this.mine = mine;
            this.timeText = timeText;
        }

        public long getId() {
            return id;
        }

        public String getText() {
            return text;
        }

        public boolean isMine() {
            return mine;
        }

        public String getTimeText() {
            return timeText;
        }
    }
}
