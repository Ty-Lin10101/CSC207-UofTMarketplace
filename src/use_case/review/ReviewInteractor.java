package use_case.review;

import Entities.Review;

import java.io.IOException;

public final class ReviewInteractor implements ReviewInputBoundary {
    private final ReviewDataAccess dataAccess;

    public ReviewInteractor(ReviewDataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    @Override
    public ReviewStatus getStatus(long conversationId) throws IOException {
        return dataAccess.getStatus(conversationId);
    }

    @Override
    public ReviewStatus submit(long conversationId, int stars, String description) throws IOException {
        if (stars < Review.MIN_STARS || stars > Review.MAX_STARS) {
            throw new IllegalArgumentException("Choose a rating from 1 to 5 stars.");
        }
        String text = description == null ? "" : description.strip();
        if (text.codePointCount(0, text.length()) > Review.MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException("Keep your review to 500 characters or fewer.");
        }
        return dataAccess.submit(conversationId, stars, text);
    }
}
