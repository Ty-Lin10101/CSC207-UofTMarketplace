package use_case.review;

import java.io.IOException;

public interface ReviewDataAccess {
    ReviewStatus getStatus(long conversationId) throws IOException;

    ReviewStatus submit(long conversationId, int stars, String description) throws IOException;
}
