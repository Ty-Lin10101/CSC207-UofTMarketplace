package use_case.chat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import entity.Conversation;
import entity.Listing;
import entity.Message;
import entity.User;

/**
 * A conversation as the chat and inbox screens show it. Contains no entities.
 *
 * @author Tony Lin
 */
public class ConversationData {
    private final long id;
    private final int listingId;
    private final String listingTitle;
    private final String listingImage;
    private final String listingCategory;
    private final String otherName;
    private final String otherUsername;
    private final boolean viewerIsSeller;
    private final List<MessageData> messages;
    private final LocalDateTime lastActivity;

    private ConversationData(Conversation conversation, String viewerUsername) {
        this.id = conversation.getId();
        final Listing listing = conversation.getListing();
        this.listingId = listing.getId();
        this.listingTitle = listing.getName();
        this.listingImage = listing.getMainImage();
        if (listing.getCategories().isEmpty()) {
            this.listingCategory = "";
        }
        else {
            this.listingCategory = listing.getCategories().get(0);
        }
        final User other = conversation.getOtherPerson();
        this.otherUsername = other.getUsername();
        this.otherName = displayName(other);
        this.viewerIsSeller = conversation.isViewerSeller();
        final List<MessageData> items = new ArrayList<>();
        for (Message message : conversation.getMessages()) {
            items.add(new MessageData(message.getId(), message.getSenderUsername().equalsIgnoreCase(viewerUsername),
                    message.getBody(), message.getSentAt()));
        }
        this.messages = Collections.unmodifiableList(items);
        this.lastActivity = conversation.getLastActivity();
    }

    /**
     * Converts a conversation for the person viewing it.
     *
     * @param conversation the conversation
     * @param viewerUsername who is looking at it
     * @return the conversation data
     */
    public static ConversationData from(Conversation conversation, String viewerUsername) {
        return new ConversationData(conversation, viewerUsername);
    }

    private static String displayName(User user) {
        String first = "";
        if (user.getFirstName() != null) {
            first = user.getFirstName();
        }
        String last = "";
        if (user.getLastName() != null) {
            last = user.getLastName();
        }
        final String name = (first + " " + last).trim();
        if (name.isEmpty()) {
            return user.getUsername();
        }
        return name;
    }

    public long getId() {
        return id;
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

    public boolean isViewerSeller() {
        return viewerIsSeller;
    }

    public List<MessageData> getMessages() {
        return messages;
    }

    public LocalDateTime getLastActivity() {
        return lastActivity;
    }

    /**
     * Returns the newest message.
     *
     * @return the last message, or null if there are none
     */
    public MessageData getLastMessage() {
        if (messages.isEmpty()) {
            return null;
        }
        return messages.get(messages.size() - 1);
    }
}
