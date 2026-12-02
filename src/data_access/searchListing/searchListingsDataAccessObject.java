package data_access.searchListing;

import Entities.Listing;
import Entities.ListingBuilder;
import database.SupabaseTable;
import data_access.JsonReader;
import use_case.searchListings.searchListingDataAccessInterface;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reads public listing rows from Supabase for the search use case. */
public final class searchListingsDataAccessObject implements searchListingDataAccessInterface {
    private final SupabaseTable listings;

    public searchListingsDataAccessObject(SupabaseTable listings) {
        if (listings == null) {
            throw new IllegalArgumentException("A listings table is required.");
        }
        this.listings = listings;
    }

    @Override
    public ArrayList<Listing> findListingsByKeyword(String keyword) {
        try {
            ArrayList<Listing> results = new ArrayList<>();
            String searchTerm = keyword == null ? "" : keyword.trim();
            for (Listing listing : readListings(Map.of("select", "*"))) {
                if (matchesAnyKeyword(listing, searchTerm)) {
                    results.add(listing);
                }
            }
            return results;
        }
        catch (IOException exception) {
            throw new IllegalStateException("Could not retrieve listings from Supabase.", exception);
        }
    }

    public Listing getListing(int id) throws IOException {
        List<Listing> matches = readListings(Map.of("select", "*", "id", "eq." + id));
        return matches.isEmpty() ? null : matches.get(0);
    }

    private List<Listing> readListings(Map<String, String> query) throws IOException {
        Object rows = new JsonReader(listings.select(query, null)).read();
        if (!(rows instanceof List)) {
            throw new IllegalStateException("Supabase returned an invalid listings response.");
        }
        List<Listing> result = new ArrayList<>();
        for (Object row : (List<?>) rows) {
            if (!(row instanceof Map)) {
                throw new IllegalStateException("Supabase returned an invalid listing row.");
            }
            result.add(mapListing((Map<?, ?>) row));
        }
        return result;
    }

    private static Listing mapListing(Map<?, ?> row) {
        Listing listing = new ListingBuilder()
                .id(integer(row.get("id")))
                .name(string(first(row, "name", "title")))
                .description(string(row.get("description")))
                .price(decimal(row.get("price")))
                .condition(string(row.get("condition")))
                .categories(strings(first(row, "categories", "category")))
                .campus(string(row.get("campus")))
                .status(status(row.get("status")))
                .imageGallery(strings(first(row, "image_gallery", "imageGallery")))
                .timePosted(timePosted(first(row, "time_posted", "created_at", "timePosted")))
                .build();

        String mainImage = string(first(row, "main_image", "mainImage"));
        if (mainImage != null && !mainImage.isBlank()) {
            listing.setMainImage(mainImage);
        }
        return listing;
    }

    private static Object first(Map<?, ?> row, String... keys) {
        for (String key : keys) {
            if (row.containsKey(key)) {
                return row.get(key);
            }
        }
        return null;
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

    private static boolean containsIgnoreCase(String value, String searchTerm) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(searchTerm.toLowerCase(Locale.ROOT));
    }

    private static boolean matchesAnyKeyword(Listing listing, String search) {
        if (search.isEmpty()) {
            return true;
        }
        for (String term : search.split("\\s+")) {
            if (containsIgnoreCase(listing.getName(), term)
                    || containsIgnoreCase(listing.getDescription(), term)) {
                return true;
            }
        }
        return false;
    }

}
