package interface_adapter.conversations;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the Messages inbox shows.
 *
 * @author Tony Lin
 */
public class ConversationsViewModel {
    public static final String CONVERSATIONS = "conversations";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private List<Row> rows = new ArrayList<>();
    private String errorMessage;

    /**
     * Shows the inbox.
     *
     * @param newRows one row per chat, most recent first
     */
    public void showRows(List<Row> newRows) {
        this.rows = new ArrayList<>(newRows);
        this.errorMessage = null;
        support.firePropertyChange(CONVERSATIONS, null, this);
    }

    /**
     * Shows why the inbox couldn't load.
     *
     * @param message the reason
     */
    public void showError(String message) {
        this.rows = new ArrayList<>();
        this.errorMessage = message;
        support.firePropertyChange(CONVERSATIONS, null, this);
    }

    /**
     * Listens for changes.
     *
     * @param listener the listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public List<Row> getRows() {
        return Collections.unmodifiableList(rows);
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /** One chat in the inbox. */
    public static final class Row {
        private final long conversationId;
        private final String otherName;
        private final String listingTitle;
        private final String preview;
        private final String timeText;
        private final String listingImage;
        private final String listingCategory;

        /**
         * Creates a row.
         *
         * @param conversationId the conversation
         * @param otherName who the chat is with
         * @param listingTitle the listing it's about
         * @param preview the latest message
         * @param timeText when it was sent
         * @param listingImage the listing's photo, or null
         * @param listingCategory the listing's category, for the placeholder picture
         */
        public Row(long conversationId, String otherName, String listingTitle, String preview, String timeText,
                   String listingImage, String listingCategory) {
            this.conversationId = conversationId;
            this.otherName = otherName;
            this.listingTitle = listingTitle;
            this.preview = preview;
            this.timeText = timeText;
            this.listingImage = listingImage;
            this.listingCategory = listingCategory;
        }

        public long getConversationId() {
            return conversationId;
        }

        public String getOtherName() {
            return otherName;
        }

        public String getListingTitle() {
            return listingTitle;
        }

        public String getPreview() {
            return preview;
        }

        public String getTimeText() {
            return timeText;
        }

        public String getListingImage() {
            return listingImage;
        }

        public String getListingCategory() {
            return listingCategory;
        }
    }
}
