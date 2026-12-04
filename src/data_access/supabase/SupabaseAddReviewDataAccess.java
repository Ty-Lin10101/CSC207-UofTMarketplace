package data_access.supabase;

import database.SupabaseRestClient;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import use_case.add_review.AddReviewDataAccess;
import use_case.add_review.ReviewTarget;
import use_case.add_review.ReviewTurn;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Uses the same table API as listing publication. Supabase RLS checks every review insert. */
public final class SupabaseAddReviewDataAccess implements AddReviewDataAccess {
    private final SupabaseTable conversations;
    private final SupabaseTable messages;
    private final SupabaseTable reviews;
    private final MarketplaceSession session;

    public SupabaseAddReviewDataAccess(SupabaseTableOperations operations, MarketplaceSession session) {
        this.conversations = new SupabaseTable(operations, "conversations");
        this.messages = new SupabaseTable(operations, "messages");
        this.reviews = new SupabaseTable(operations, "reviews");
        this.session = session;
    }

    @Override
    public ReviewTarget findTarget(long conversationId) throws IOException {
        if (!session.isSignedIn()) {
            throw new IOException("Sign in to review a marketplace user.");
        }
        String reviewer = uuid(session.getProfileId());
        Map<?, ?> row = firstRow(conversations.select(Map.of("id", "eq." + conversationId,
                "select", "listing_id,buyer_id,seller_id", "limit", "1"), session.getAccessToken()));
        if (row == null) {
            return null;
        }
        String buyer = uuid(row.get("buyer_id"));
        String seller = uuid(row.get("seller_id"));
        if (buyer.equals(seller) || (!reviewer.equals(buyer) && !reviewer.equals(seller))) {
            return null;
        }
        return new ReviewTarget(conversationId, number(row.get("listing_id")), reviewer,
                reviewer.equals(buyer) ? seller : buyer);
    }

    @Override
    public boolean hasReviewed(ReviewTarget target) throws IOException {
        return firstRow(reviews.select(Map.of("select", "id", "reviewer_id", "eq." + target.getReviewerId(),
                "reviewee_id", "eq." + target.getRevieweeId(), "limit", "1"), session.getAccessToken())) != null;
    }

    @Override
    public ReviewTurn findNextTurn(ReviewTarget target, Long afterMessageId, String senderId) throws IOException {
        Map<String, String> query = new HashMap<>(Map.of("select", "id,sender_id",
                "conversation_id", "eq." + target.getConversationId(), "order", "id.asc", "limit", "1"));
        if (afterMessageId != null) {
            query.put("id", "gt." + afterMessageId);
        }
        query.put("sender_id", senderId == null
                ? "in.(" + target.getReviewerId() + "," + target.getRevieweeId() + ")" : "eq." + senderId);
        Map<?, ?> row = firstRow(messages.select(query, session.getAccessToken()));
        return row == null ? null : new ReviewTurn(number(row.get("id")), uuid(row.get("sender_id")));
    }

    @Override
    public void saveReview(ReviewTarget target, int stars, String description) throws IOException {
        try {
            String saved = reviews.insert(Map.of("reviewer_id", target.getReviewerId(),
                    "reviewee_id", target.getRevieweeId(), "listing_id", target.getListingId(),
                    "star_rating", stars, "description", description, "is_item_bought", false,
                    "time_reviewed", Instant.now().toString()), session.getAccessToken());
            if (firstRow(saved) == null) {
                throw new IOException("Supabase did not confirm the review.");
            }
        } catch (SupabaseRestClient.RequestException exception) {
            if (exception.getStatusCode() != 409 || !hasReviewed(target)) {
                throw exception;
            }
        }
    }

    private static Map<?, ?> firstRow(String json) throws IOException {
        final Object parsed;
        try {
            parsed = Json.parse(json);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Supabase returned an invalid reviews response.", exception);
        }
        if (parsed instanceof List) {
            List<?> rows = (List<?>) parsed;
            if (rows.isEmpty()) {
                return null;
            }
            if (rows.size() == 1 && rows.get(0) instanceof Map) {
                return (Map<?, ?>) rows.get(0);
            }
        }
        throw new IOException("Expected a single review record.");
    }

    private static long number(Object value) throws IOException {
        if (value instanceof BigDecimal) {
            try {
                return ((BigDecimal) value).longValueExact();
            } catch (ArithmeticException exception) {
                throw new IOException("Invalid review or conversation ID.", exception);
            }
        }
        throw new IOException("Missing review or conversation ID.");
    }

    private static String uuid(Object value) throws IOException {
        if (value instanceof String) {
            try {
                return UUID.fromString((String) value).toString();
            } catch (IllegalArgumentException exception) {
                throw new IOException("Supabase returned an invalid review participant.", exception);
            }
        }
        throw new IOException("Supabase returned no review participant.");
    }
}
