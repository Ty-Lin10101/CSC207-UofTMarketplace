package data_access;

import Entities.Listing;
import Entities.User;
import data_access.supabase.Json;
import database.SupabaseRestClient;
import database.SupabaseTable;
import database.SupabaseTableOperations;
import database.SupabaseUserSession;
import use_case.create_listing.CreateListingDataAccessInterface;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Publishes listings and their photo references through the team's Supabase tables. */
public final class SupabaseCreateListingDataAccessObject implements CreateListingDataAccessInterface {
    private final SupabaseTable listings;
    private final SupabaseTable images;
    private final SupabaseUserSession session;

    public SupabaseCreateListingDataAccessObject(SupabaseTableOperations operations, SupabaseUserSession session) {
        this.listings = new SupabaseTable(operations, "listings");
        this.images = new SupabaseTable(operations, "listing_images");
        this.session = session;
    }

    @Override
    public Optional<User> getCurrentUser() {
        synchronized (session) {
            return session.isSignedIn() ? Optional.ofNullable(session.getCurrentUser()) : Optional.empty();
        }
    }

    @Override
    public void saveListing(Listing listing) throws IOException {
        final String token;
        final String sellerId;
        synchronized (session) {
            User seller = getCurrentUser().orElse(null);
            if (listing.getId() != 0 || seller == null || seller != listing.getSeller()) {
                throw new IOException("Only the signed-in seller can publish a new listing.");
            }
            sellerId = session.userId().orElseThrow(() -> new IOException("Sign in to publish a new listing."));
            token = session.getAccessToken();
        }

        int listingId = insertListing(listing, sellerId, token);
        try {
            List<String> photoUrls = listing.getImageGallery();
            for (int index = 0; index < photoUrls.size(); index++) {
                images.insert(Map.of("listing_id", listingId, "storage_path", photoUrls.get(index),
                        "is_main", index == 0), token);
            }
        } catch (IOException exception) {
            rollbackListing(listingId, sellerId, token, exception);
            throw exception;
        }

        listing.setId(listingId);
        listing.getSeller().addListing(listing);
    }

    private int insertListing(Listing listing, String sellerId, String token) throws IOException {
        try {
            String response = listings.insert(Map.of(
                    "name", listing.getName(),
                    "description", listing.getDescription(),
                    "price", BigDecimal.valueOf(listing.getPrice()),
                    "categories", listing.getCategories(),
                    "condition", listing.getCondition(),
                    "campus", listing.getCampus(),
                    "status", Listing.Status.Active.name(),
                    "seller_id", sellerId,
                    "time_posted", Instant.now().toString()), token);
            return readListingId(response);
        } catch (SupabaseRestClient.RequestException exception) {
            int status = exception.getStatusCode();
            if (status >= 400 && status < 500 && status != 408) {
                throw exception;
            }
            throw new UnconfirmedSaveException(exception);
        } catch (IOException exception) {
            throw new UnconfirmedSaveException(exception);
        }
    }

    private void rollbackListing(int listingId, String sellerId, String token, IOException saveFailure)
            throws UnconfirmedSaveException {
        try {
            String response = listings.delete(Map.of("id", "eq." + listingId, "seller_id", "eq." + sellerId), token);
            if (readListingId(response) != listingId) {
                throw new IOException("Supabase did not confirm deletion of the new listing.");
            }
        } catch (IOException cleanupFailure) {
            saveFailure.addSuppressed(cleanupFailure);
            throw new UnconfirmedSaveException(saveFailure);
        }
    }

    private static int readListingId(String response) throws IOException {
        try {
            Object parsed = Json.parse(response);
            if (!(parsed instanceof List)) {
                throw new IllegalArgumentException("Expected listing rows.");
            }
            List<?> rows = (List<?>) parsed;
            if (rows.size() != 1 || !(rows.get(0) instanceof Map)) {
                throw new IllegalArgumentException("Expected exactly one listing row.");
            }
            Object value = ((Map<?, ?>) rows.get(0)).get("id");
            if (!(value instanceof Number)) {
                throw new IllegalArgumentException("Expected a numeric listing ID.");
            }
            int id = new BigDecimal(value.toString()).intValueExact();
            if (id <= 0) {
                throw new IllegalArgumentException("Expected a positive listing ID.");
            }
            return id;
        } catch (IllegalArgumentException | ArithmeticException exception) {
            throw new IOException("Supabase returned an invalid listing ID.", exception);
        }
    }
}
