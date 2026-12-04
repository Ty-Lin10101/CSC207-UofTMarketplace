package data_access.supabase;

import database.SupabaseRestClient;
import use_case.review.ReviewDataAccess;
import use_case.review.ReviewStatus;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/** The database derives both account IDs and checks eligibility from chat history. */
public final class SupabaseReviewDataAccess implements ReviewDataAccess {
    private final SupabaseRestClient client;
    private final MarketplaceSession session;

    public SupabaseReviewDataAccess(SupabaseRestClient client, MarketplaceSession session) {
        this.client = client;
        this.session = session;
    }

    @Override
    public ReviewStatus getStatus(long conversationId) throws IOException {
        return request("marketplace_review_status", Map.of("p_conversation_id", conversationId));
    }

    @Override
    public ReviewStatus submit(long conversationId, int stars, String description) throws IOException {
        return request("submit_marketplace_review", Map.of("p_conversation_id", conversationId,
                "p_stars", stars, "p_description", description));
    }

    private ReviewStatus request(String function, Map<String, ?> arguments) throws IOException {
        if (!session.isSignedIn()) {
            throw new IOException("Sign in to review a marketplace user.");
        }
        String result = client.rpc(function, arguments, session.getAccessToken());
        try {
            Object parsed = Json.parse(result);
            if (parsed instanceof String) {
                return ReviewStatus.valueOf(((String) parsed).toUpperCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Supabase returned an invalid review status.", exception);
        }
        throw new IOException("Supabase returned no review status.");
    }
}
