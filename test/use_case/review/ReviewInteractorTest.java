package use_case.review;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ReviewInteractorTest {
    @Test
    void validatesStarsAndCommentBeforeSaving() throws Exception {
        AtomicReference<String> sent = new AtomicReference<>();
        ReviewInteractor interactor = new ReviewInteractor(new ReviewDataAccess() {
            @Override
            public ReviewStatus getStatus(long conversationId) {
                return ReviewStatus.AVAILABLE;
            }

            @Override
            public ReviewStatus submit(long conversationId, int stars, String description) {
                assertEquals(12L, conversationId);
                assertEquals(5, stars);
                sent.set(description);
                return ReviewStatus.SUBMITTED;
            }
        });

        assertThrows(IllegalArgumentException.class, () -> interactor.submit(12, 0, "Hi"));
        assertThrows(IllegalArgumentException.class, () -> interactor.submit(12, 6, "Hi"));
        assertThrows(IllegalArgumentException.class, () -> interactor.submit(12, 5, "x".repeat(501)));
        assertNull(sent.get());
        assertEquals(ReviewStatus.AVAILABLE, interactor.getStatus(12));
        assertEquals(ReviewStatus.SUBMITTED, interactor.submit(12, 5, "  Easy pickup  "));
        assertEquals("Easy pickup", sent.get());
    }
}
