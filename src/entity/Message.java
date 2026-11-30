package entity;

import java.time.LocalDateTime;

/**
 * One chat message.
 *
 * @author Tony Lin
 */
public class Message {
    /** The longest a message can be. */
    public static final int MAX_LENGTH = 2000;

    private final long id;
    private final String senderUsername;
    private final String body;
    private final LocalDateTime sentAt;

    /**
     * Creates a message.
     *
     * @param id the message ID
     * @param senderUsername who sent it
     * @param body the text
     * @param sentAt when it was sent
     */
    public Message(long id, String senderUsername, String body, LocalDateTime sentAt) {
        this.id = id;
        this.senderUsername = senderUsername;
        this.body = body;
        this.sentAt = sentAt;
    }

    public long getId() {
        return id;
    }

    public String getSenderUsername() {
        return senderUsername;
    }

    public String getBody() {
        return body;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}
