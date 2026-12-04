package use_case.add_review;

/** The listing and participants resolved from the selected conversation. */
public final class ReviewTarget {
    private final long conversationId;
    private final long listingId;
    private final String reviewerId;
    private final String revieweeId;

    public ReviewTarget(long conversationId, long listingId, String reviewerId, String revieweeId) {
        this.conversationId = conversationId;
        this.listingId = listingId;
        this.reviewerId = reviewerId;
        this.revieweeId = revieweeId;
    }

    public long getConversationId() {
        return conversationId;
    }

    public long getListingId() {
        return listingId;
    }

    public String getReviewerId() {
        return reviewerId;
    }

    public String getRevieweeId() {
        return revieweeId;
    }
}
