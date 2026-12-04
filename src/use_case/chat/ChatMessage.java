package use_case.chat;

import java.time.Instant;

public final class ChatMessage {
    private final String body;
    private final boolean sentByMe;
    private final Instant sentAt;

    public ChatMessage(String body, boolean sentByMe, Instant sentAt) {
        this.body = body;
        this.sentByMe = sentByMe;
        this.sentAt = sentAt;
    }

    public String getBody() {
        return body;
    }

    public boolean isSentByMe() {
        return sentByMe;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
