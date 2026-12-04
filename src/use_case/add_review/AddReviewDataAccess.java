package use_case.add_review;

import java.io.IOException;

public interface AddReviewDataAccess {
    ReviewTarget findTarget(long conversationId) throws IOException;

    boolean hasReviewed(ReviewTarget target) throws IOException;

    /** Returns the next message by the requested account, or the first by either participant if the sender is null. */
    ReviewTurn findNextTurn(ReviewTarget target, Long afterMessageId, String senderId) throws IOException;

    /** An already submitted review for the same pair also counts as success. */
    void saveReview(ReviewTarget target, int stars, String description) throws IOException;
}
