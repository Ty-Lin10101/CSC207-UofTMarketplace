package data_access;

import Entities.Listing;
import Entities.User;
import data_access.supabase.Json;
import database.SupabaseRestClient;
import database.SupabaseUserSession;
import use_case.create_listing.CreateListingDataAccessInterface;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/** Saves a listing and its photo references in one authenticated database transaction. */
public final class SupabaseCreateListingDataAccessObject implements CreateListingDataAccessInterface {
    private final SupabaseRestClient client;
    private final SupabaseUserSession session;

    public SupabaseCreateListingDataAccessObject(SupabaseRestClient client, SupabaseUserSession session) {
        this.client = client;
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
        synchronized (session) {
            User seller = getCurrentUser().orElse(null);
            if (listing.getId() != 0 || seller == null || seller != listing.getSeller()) {
                throw new IOException("Only the signed-in seller can publish a new listing.");
            }
            token = session.getAccessToken();
        }

        final String response;
        try {
            response = client.rpc("publish_marketplace_listing", Map.of(
                    "p_name", listing.getName(),
                    "p_description", listing.getDescription(),
                    "p_price", BigDecimal.valueOf(listing.getPrice()),
                    "p_categories", listing.getCategories(),
                    "p_condition", listing.getCondition(),
                    "p_campus", listing.getCampus(),
                    "p_photo_urls", listing.getImageGallery()), token);
        } catch (SupabaseRestClient.RequestException exception) {
            int status = exception.getStatusCode();
            if (status < 400 || status >= 500 || status == 408) {
                throw new UnconfirmedSaveException(exception);
            }
            throw exception;
        } catch (IOException exception) {
            throw new UnconfirmedSaveException(exception);
        }

        final int id;
        try {
            Object parsed = Json.parse(response);
            if (!(parsed instanceof Number)) {
                throw new IllegalArgumentException("Expected a numeric listing ID.");
            }
            id = new BigDecimal(parsed.toString()).intValueExact();
            if (id <= 0) {
                throw new IllegalArgumentException("Expected a positive listing ID.");
            }
        } catch (IllegalArgumentException | ArithmeticException exception) {
            throw new UnconfirmedSaveException(exception);
        }
        listing.setId(id);
        listing.getSeller().addListing(listing);
    }
}
