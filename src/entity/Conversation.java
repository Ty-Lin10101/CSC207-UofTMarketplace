package entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A chat between a buyer and a seller about one listing, as seen by one of them.
 *
 * @author Tony Lin
 */
public class Conversation {
    private final long id;
    private final Listing listing;
    private final User otherPerson;
    private final boolean viewerIsSeller;
    private final List<Message> messages;
    private final LocalDateTime lastActivity;

    /**
     * Creates a conversation.
     *
     * @param id the conversation ID
     * @param listing the listing it's about
     * @param otherPerson the person the viewer is talking to
     * @param viewerIsSeller whether the viewer is the seller
     * @param messages the messages, oldest first (may be only the latest one, for an inbox)
     * @param lastActivity when the last message was sent
     */
    public Conversation(long id, Listing listing, User otherPerson, boolean viewerIsSeller, List<Message> messages,
                        LocalDateTime lastActivity) {
        this.id = id;
        this.listing = listing;
        this.otherPerson = otherPerson;
        this.viewerIsSeller = viewerIsSeller;
        this.messages = new ArrayList<>(messages);
        this.lastActivity = lastActivity;
    }

    public long getId() {
        return id;
    }

    public Listing getListing() {
        return listing;
    }

    public User getOtherPerson() {
        return otherPerson;
    }

    public boolean isViewerSeller() {
        return viewerIsSeller;
    }

    public List<Message> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    public LocalDateTime getLastActivity() {
        return lastActivity;
    }

    /**
     * Returns the newest message.
     *
     * @return the last message, or null if nobody has written yet
     */
    public Message getLastMessage() {
        if (messages.isEmpty()) {
            return null;
        }
        return messages.get(messages.size() - 1);
    }
}
