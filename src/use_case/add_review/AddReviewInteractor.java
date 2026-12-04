package use_case.add_review;

import Entities.Review;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

public final class AddReviewInteractor implements AddReviewInputBoundary {
    private static final int REQUIRED_TURNS = 4;

    private final AddReviewDataAccess dataAccess;
    private final Set<Long> qualifiedConversations = new HashSet<>();

    public AddReviewInteractor(AddReviewDataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    @Override
    public ReviewStatus getStatus(long conversationId) throws IOException {
        return status(dataAccess.findTarget(conversationId));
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
        ReviewTarget target = dataAccess.findTarget(conversationId);
        ReviewStatus current = status(target);
        if (current != ReviewStatus.AVAILABLE) {
            return current;
        }
        dataAccess.saveReview(target, stars, text);
        return ReviewStatus.SUBMITTED;
    }

    private ReviewStatus status(ReviewTarget target) throws IOException {
        if (target == null) {
            return ReviewStatus.WAITING;
        }
        if (dataAccess.hasReviewed(target)) {
            return ReviewStatus.SUBMITTED;
        }
        if (qualifiedConversations.contains(target.getConversationId()) || hasEnoughTurns(target)) {
            qualifiedConversations.add(target.getConversationId());
            return ReviewStatus.AVAILABLE;
        }
        return ReviewStatus.WAITING;
    }

    private boolean hasEnoughTurns(ReviewTarget target) throws IOException {
        Long lastMessageId = null;
        String nextSender = null;
        for (int turn = 0; turn < REQUIRED_TURNS; turn++) {
            ReviewTurn next = dataAccess.findNextTurn(target, lastMessageId, nextSender);
            if (next == null) {
                return false;
            }
            lastMessageId = next.getMessageId();
            nextSender = target.getReviewerId().equals(next.getSenderId())
                    ? target.getRevieweeId() : target.getReviewerId();
        }
        return true;
    }
}
