package data_access.view_profile;

import Entities.Listing;
import Entities.ListingBuilder;
import Entities.Review;
import Entities.User;
import data_access.JsonReader;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import use_case.view_profile.ViewProfileDataAccessInterface;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads a public profile, the seller's listings and their reviews from Supabase for Use Case 3,
 * View Profile.
 * Profiles are public, so this works whether or not the viewer is signed in.
 *
 * @author Tony Lin
 */
public class ViewProfileDataAccessObject implements ViewProfileDataAccessInterface {
    /** The column in {@code listings} that holds the seller's {@code profiles.id}. */
    static final String SELLER_COLUMN = "seller_id";
    private static final String PROFILE_COLUMNS = "id,username,first_name,last_name,profile_image,bio,campus";

    private final SupabaseTable profiles;
    private final SupabaseTable listings;
    private final SupabaseTable reviews;
    private final SupabaseUserSession session;

    public ViewProfileDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.profiles = new SupabaseTable(operations, "profiles");
        this.listings = new SupabaseTable(operations, "listings");
        this.reviews = new SupabaseTable(operations, "reviews");
        this.session = session;
    }

    @Override
    public User getUser(String username) throws IOException {
        if (username == null || username.isBlank()) {
            return null;
        }
        final List<?> rows = rows(profiles.select(Map.of("select", PROFILE_COLUMNS,
                "username", "eq." + username.trim().toLowerCase(Locale.ROOT), "limit", "1"),
                session.getAccessToken()));
        if (rows.isEmpty()) {
            return null;
        }
        final Map<?, ?> row = (Map<?, ?>) rows.get(0);
        final User user = new User(text(row.get("first_name")), text(row.get("last_name")),
                text(row.get("username")), null, null, text(row.get("profile_image")), text(row.get("bio")),
                text(row.get("campus")));
        final String profileId = text(row.get("id"));
        for (Object listingRow : rows(listings.select(Map.of("select", "id,name,price,status",
                SELLER_COLUMN, "eq." + profileId, "order", "id.asc"), session.getAccessToken()))) {
            user.addListing(toListing((Map<?, ?>) listingRow, user));
        }
        final List<Review> received = new ArrayList<>();
        for (Object reviewRow : rows(reviews.select(Map.of("select", "id,star_rating,description",
                "reviewee_id", "eq." + profileId, "order", "time_reviewed.desc,id.desc"),
                session.getAccessToken()))) {
            final Map<?, ?> review = (Map<?, ?>) reviewRow;
            final Object stars = review.get("star_rating");
            if (stars instanceof Number) {
                received.add(new Review(text(review.get("id")), null, user, 0,
                        ((Number) stars).floatValue(), text(review.get("description")), false, null));
            }
        }
        user.setReviews(received);
        return user;
    }

    @Override
    public String getCurrentUsername() {
        return session.getCurrentUsername();
    }

    private static Listing toListing(Map<?, ?> row, User seller) {
        return new ListingBuilder()
                .id(((Number) row.get("id")).intValue())
                .name(text(row.get("name")))
                .price(((Number) row.get("price")).doubleValue())
                .status(status(row.get("status")))
                .seller(seller)
                .build();
    }

    private static Listing.Status status(Object value) {
        Listing.Status result = Listing.Status.Active;
        for (Listing.Status status : Listing.Status.values()) {
            if (status.name().equalsIgnoreCase(text(value))) {
                result = status;
            }
        }
        return result;
    }

    private static List<?> rows(String json) throws IOException {
        final Object parsed;
        try {
            parsed = new JsonReader(json).read();
        }
        catch (IllegalArgumentException | IllegalStateException exception) {
            throw new IOException("Supabase returned invalid JSON.", exception);
        }
        if (!(parsed instanceof List)) {
            throw new IOException("Supabase returned an unexpected response.");
        }
        for (Object row : (List<?>) parsed) {
            if (!(row instanceof Map)) {
                throw new IOException("Supabase returned an unexpected row.");
            }
        }
        return (List<?>) parsed;
    }

    private static String text(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString();
    }
}
