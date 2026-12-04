package use_case.add_review;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class AddReviewInteractorTest {
    @Test
    void validatesStarsAndCommentBeforeSaving() throws Exception {
        ReviewStore store = new ReviewStore();
        store.turns.addAll(List.of(new ReviewTurn(1, "buyer"), new ReviewTurn(2, "seller"),
                new ReviewTurn(3, "buyer"), new ReviewTurn(4, "seller")));
        AddReviewInteractor interactor = new AddReviewInteractor(store);

        assertThrows(IllegalArgumentException.class, () -> interactor.submit(12, 0, "Hi"));
        assertThrows(IllegalArgumentException.class, () -> interactor.submit(12, 6, "Hi"));
        assertThrows(IllegalArgumentException.class, () -> interactor.submit(12, 5, "x".repeat(501)));
        assertNull(store.saved);
        assertEquals(ReviewStatus.AVAILABLE, interactor.getStatus(12));
        assertEquals(ReviewStatus.SUBMITTED, interactor.submit(12, 5, "  Easy pickup  "));
        assertEquals("Easy pickup", store.saved);
    }

    @Test
    void requiresFourAlternatingTurnsAndRemembersTheReviewAcrossConversations() throws Exception {
        ReviewStore store = new ReviewStore();
        for (int id = 1; id <= 110; id++) {
            store.turns.add(new ReviewTurn(id, "buyer"));
        }
        store.turns.add(new ReviewTurn(111, "seller"));
        store.turns.add(new ReviewTurn(112, "buyer"));
        AddReviewInteractor interactor = new AddReviewInteractor(store);

        assertEquals(ReviewStatus.WAITING, interactor.submit(12, 5, "Too early"));
        assertNull(store.saved);
        store.turns.add(new ReviewTurn(113, "seller"));
        assertEquals(ReviewStatus.AVAILABLE, interactor.getStatus(12));
        assertEquals(ReviewStatus.SUBMITTED, interactor.submit(12, 5, "Great"));
        assertEquals(ReviewStatus.SUBMITTED, new AddReviewInteractor(store).submit(13, 5, "Duplicate"));
        assertEquals("Great", store.saved);
    }

    private static final class ReviewStore implements AddReviewDataAccess {
        private final List<ReviewTurn> turns = new ArrayList<>();
        private String saved;

        @Override
        public ReviewTarget findTarget(long conversationId) {
            return new ReviewTarget(conversationId, 42, "buyer", "seller");
        }

        @Override
        public boolean hasReviewed(ReviewTarget target) {
            return saved != null;
        }

        @Override
        public ReviewTurn findNextTurn(ReviewTarget target, Long afterMessageId, String senderId) {
            return turns.stream().filter(turn -> afterMessageId == null || turn.getMessageId() > afterMessageId)
                    .filter(turn -> senderId == null || turn.getSenderId().equals(senderId)).findFirst().orElse(null);
        }

        @Override
        public void saveReview(ReviewTarget target, int stars, String description) {
            assertEquals(12L, target.getConversationId());
            assertEquals(5, stars);
            saved = description;
        }
    }
}
