package data_access.ViewListingDetails;

import Entities.Listing;
import Entities.ListingBuilder;
import Entities.Review;
import Entities.User;
import data_access.JsonReader;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import use_case.ViewListingDetails.ViewListingDetailsDataAccessInterface;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reads one listing, its seller, images and seller reviews from Supabase. */
public final class SupabaseViewListingDetailsDataAccessObject
        implements ViewListingDetailsDataAccessInterface {
    private final SupabaseTable listings;
    private final SupabaseTable profiles;
    private final SupabaseTable images;
    private final SupabaseTable reviews;
    private final SupabaseUserSession session;

    public SupabaseViewListingDetailsDataAccessObject(
            SupabaseTableOperations operations, SupabaseUserSession session) {
        this.listings = new SupabaseTable(operations, "listings");
        this.profiles = new SupabaseTable(operations, "profiles");
        this.images = new SupabaseTable(operations, "listing_images");
        this.reviews = new SupabaseTable(operations, "reviews");
        this.session = session;
    }

    @Override
    public Listing getListingByID(int listingId) {
        if (listingId <= 0) {
            return null;
        }
        try {
            String token = session == null ? null : session.getAccessToken();
            List<Map<?, ?>> rows = selectRows(listings, "id", listingId, token);
            if (rows.isEmpty()) {
                return null;
            }
            if (rows.size() != 1) {
                throw new IllegalStateException("Expected one listing from Supabase.");
            }
            Map<?, ?> row = rows.get(0);
            String sellerId = string(row.get("seller_id"));
            if (sellerId == null || sellerId.isBlank()) {
                throw new IllegalStateException("The listing has no seller ID.");
            }
            User seller = loadSeller(sellerId, token);
            Listing listing = new ListingBuilder()
                    .id(integer(row.get("id")))
                    .name(string(row.get("name")))
                    .description(string(row.get("description")))
                    .price(decimal(row.get("price")))
                    .condition(string(row.get("condition")))
                    .categories(strings(row.get("categories")))
                    .campus(string(row.get("campus")))
                    .status(status(row.get("status")))
                    .seller(seller)
                    .timePosted(timePosted(row.get("time_posted")))
                    .build();
            List<String> gallery = new ArrayList<>();
            String mainImage = null;
            for (Map<?, ?> image : selectRows(images, "listing_id", listingId, token)) {
                String path = string(image.get("storage_path"));
                if (path == null || path.isBlank()) {
                    throw new IllegalStateException("A listing image has no storage path.");
                }
                gallery.add(path);
                if (Boolean.TRUE.equals(image.get("is_main"))) {
                    mainImage = path;
                }
            }
            listing.setImageGallery(gallery);
            if (mainImage != null) {
                listing.setMainImage(mainImage);
            }
            return listing;
        }
        catch (IOException | IllegalArgumentException exception) {
            throw new IllegalStateException("Could not retrieve listing details from Supabase.", exception);
        }
    }

    private User loadSeller(String sellerId, String token) throws IOException {
        List<Map<?, ?>> rows = selectRows(profiles, "id", sellerId, token);
        if (rows.size() != 1) {
            throw new IllegalStateException("The listing seller could not be retrieved.");
        }
        Map<?, ?> row = rows.get(0);
        User seller = new User();
        seller.setUsername(string(row.get("username")));
        seller.setFirstName(string(row.get("first_name")));
        seller.setLastName(string(row.get("last_name")));
        seller.setProfileImage(string(row.get("profile_image")));
        seller.setBio(string(row.get("bio")));
        seller.setCampus(string(row.get("campus")));
        seller.setAccountCreatedDate(timePosted(row.get("account_created_at")));
        for (Map<?, ?> review : selectRows(reviews, "reviewee_id", sellerId, token)) {
            float stars = (float) decimal(review.get("star_rating"));
            if (!Float.isFinite(stars) || stars < 1 || stars > 5) {
                throw new IllegalStateException("Supabase returned an invalid seller rating.");
            }
            Object reviewedListing = review.get("listing_id");
            seller.addReview(new Review(string(review.get("id")), null, seller,
                    reviewedListing == null ? 0 : integer(reviewedListing), stars,
                    string(review.get("description")), Boolean.TRUE.equals(review.get("is_item_bought")),
                    timePosted(review.get("time_reviewed"))));
        }
        return seller;
    }

    private static List<Map<?, ?>> selectRows(SupabaseTable table, String column,
                                             Object id, String token) throws IOException {
        Object response = new JsonReader(table.select(
                Map.of("select", "*", column, "eq." + id), token)).read();
        if (!(response instanceof List<?>)) {
            throw new IllegalStateException("Supabase returned an invalid rows response.");
        }
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Object row : (List<?>) response) {
            if (!(row instanceof Map<?, ?>)) {
                throw new IllegalStateException("Supabase returned an invalid row.");
            }
            rows.add((Map<?, ?>) row);
        }
        return rows;
    }

    private static String string(Object value) {
        return value == null ? null : value.toString();
    }

    private static int integer(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(string(value));
        }
        catch (RuntimeException exception) {
            throw new IllegalStateException("Supabase returned an invalid listing id.", exception);
        }
    }

    private static double decimal(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(string(value));
        }
        catch (RuntimeException exception) {
            throw new IllegalStateException("Supabase returned an invalid listing price.", exception);
        }
    }

    private static List<String> strings(Object value) {
        ArrayList<String> values = new ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                if (item != null) {
                    values.add(item.toString());
                }
            }
        }
        else if (value != null) {
            values.add(value.toString());
        }
        return values;
    }

    private static Listing.Status status(Object value) {
        if (value == null) {
            return Listing.Status.Active;
        }
        try {
            String normalized = value.toString().trim().toLowerCase(Locale.ROOT);
            for (Listing.Status status : Listing.Status.values()) {
                if (status.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                    return status;
                }
            }
            throw new IllegalArgumentException("Unknown listing status.");
        }
        catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Supabase returned an invalid listing status.", exception);
        }
    }

    private static LocalDateTime timePosted(Object value) {
        if (value == null) {
            return LocalDateTime.now();
        }
        String timestamp = value.toString();
        try {
            return OffsetDateTime.parse(timestamp).toLocalDateTime();
        }
        catch (RuntimeException ignored) {
            try {
                return Instant.parse(timestamp).atOffset(ZoneOffset.UTC).toLocalDateTime();
            }
            catch (RuntimeException ignoredAgain) {
                try {
                    return LocalDateTime.parse(timestamp);
                }
                catch (RuntimeException exception) {
                    throw new IllegalStateException("Supabase returned an invalid listing timestamp.", exception);
                }
            }
        }
    }

}
