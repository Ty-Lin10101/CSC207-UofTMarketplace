package interface_adapter.add_review;

import use_case.add_review.AddReviewInputBoundary;
import use_case.add_review.ReviewStatus;

import java.io.IOException;

public final class AddReviewController {
    private final AddReviewInputBoundary reviews;

    public AddReviewController(AddReviewInputBoundary reviews) {
        this.reviews = reviews;
    }

    public ReviewStatus getStatus(long conversationId) throws IOException {
        return reviews.getStatus(conversationId);
    }

    public ReviewStatus submit(long conversationId, Integer stars, String description) throws IOException {
        return reviews.submit(conversationId, stars == null ? 0 : stars, description);
    }
}
