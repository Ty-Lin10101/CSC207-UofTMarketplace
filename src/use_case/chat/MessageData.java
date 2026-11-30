package use_case.chat;

import java.time.LocalDateTime;

/**
 * One message, as a chat screen shows it.
 *
 * @author Tony Lin
 */
public class MessageData {
    private final long id;
    private final boolean fromViewer;
    private final String body;
    private final LocalDateTime sentAt;

    /**
     * Creates message data.
     *
     * @param id the message ID
     * @param fromViewer whether the person looking at the chat sent it
     * @param body the text
     * @param sentAt when it was sent
     */
    public MessageData(long id, boolean fromViewer, String body, LocalDateTime sentAt) {
        this.id = id;
        this.fromViewer = fromViewer;
        this.body = body;
        this.sentAt = sentAt;
    }

    public long getId() {
        return id;
    }

    public boolean isFromViewer() {
        return fromViewer;
    }

    public String getBody() {
        return body;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}
