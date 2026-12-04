package use_case.add_review;

/** The first message in an alternating turn. */
public final class ReviewTurn {
    private final long messageId;
    private final String senderId;

    public ReviewTurn(long messageId, String senderId) {
        this.messageId = messageId;
        this.senderId = senderId;
    }

    public long getMessageId() {
        return messageId;
    }

    public String getSenderId() {
        return senderId;
    }
}
