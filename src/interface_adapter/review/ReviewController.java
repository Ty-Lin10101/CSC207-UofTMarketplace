package interface_adapter.review;

import use_case.review.ReviewInputBoundary;
import use_case.review.ReviewStatus;

import java.io.IOException;

public final class ReviewController {
    private final ReviewInputBoundary reviews;

    public ReviewController(ReviewInputBoundary reviews) {
        this.reviews = reviews;
    }

    public ReviewStatus getStatus(long conversationId) throws IOException {
        return reviews.getStatus(conversationId);
    }

    public ReviewStatus submit(long conversationId, Integer stars, String description) throws IOException {
        return reviews.submit(conversationId, stars == null ? 0 : stars, description);
    }
}
