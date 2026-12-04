package use_case.add_review;

import java.io.IOException;

public interface AddReviewInputBoundary {
    ReviewStatus getStatus(long conversationId) throws IOException;

    ReviewStatus submit(long conversationId, int stars, String description) throws IOException;
}
