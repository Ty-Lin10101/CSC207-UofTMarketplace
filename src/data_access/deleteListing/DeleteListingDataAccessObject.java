package data_access.deleteListing;

import data_access.supabase.Json;
import data_access.supabase.MarketplaceSession;
import database.SupabaseRestClient;
import database.SupabaseTable;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import use_case.deleteListing.DeleteListingDataAccessInterface;

/**
 * Deletes only rows authorized by Supabase RLS. The listings table must have an owner-delete policy,
 * and bookmark rows should reference listings with ON DELETE CASCADE.
 */
public final class DeleteListingDataAccessObject implements DeleteListingDataAccessInterface {
    private static final String IMAGE_BUCKET = "listing_images";
    private static final Logger LOGGER = Logger.getLogger(DeleteListingDataAccessObject.class.getName());

    private final SupabaseTable listings;
    private final SupabaseTable images;
    private final SupabaseRestClient restClient;
    private final MarketplaceSession session;

    public DeleteListingDataAccessObject(SupabaseTable listings, MarketplaceSession session) {
        this(listings, SupabaseRestClient.fromEnvironment(), session);
    }

    public DeleteListingDataAccessObject(SupabaseTable listings, SupabaseRestClient restClient,
                                         MarketplaceSession session) {
        if (listings == null || session == null) {
            throw new IllegalArgumentException("The listings table and user session are required.");
        }
        if (restClient == null) {
            throw new IllegalArgumentException("The Supabase REST client is required.");
        }
        this.listings = listings;
        this.restClient = restClient;
        this.images = new SupabaseTable(restClient, "listing_images");
        this.session = session;
    }

    @Override
    public boolean deleteListing(int listingId) throws IOException {
        if (listingId <= 0) {
            return false;
        }
        if (!session.isSignedIn()) {
            throw new IOException("Sign in to delete a listing.");
        }
        String token = session.getAccessToken();
        String imageResponse = images.select(
                Map.of("listing_id", "eq." + listingId, "select", "storage_path"), token);
        List<String> imagePaths = readImagePaths(imageResponse);

        if (imagePaths.isEmpty()) {
            LOGGER.log(Level.WARNING,
                    "No listing image paths were returned for listing {0}; skipping Storage deletion.",
                    listingId);
        } else {
            LOGGER.log(Level.INFO, "Deleting {0} Storage object(s) for listing {1}: {2}",
                    new Object[]{imagePaths.size(), listingId, imagePaths});
            restClient.deleteStorageObjects(IMAGE_BUCKET, imagePaths, token);
        }

        String response = listings.delete(Map.of("id", "eq." + listingId), token);
        final Object parsed;
        try {
            parsed = Json.parse(response);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Supabase returned an invalid listing deletion response.", exception);
        }
        if (!(parsed instanceof List)) {
            throw new IOException("Expected deleted listing rows from Supabase.");
        }
        List<?> deletedRows = (List<?>) parsed;
        if (deletedRows.size() > 1) {
            throw new IOException("Supabase returned multiple rows for one listing deletion.");
        }
        if (deletedRows.size() != 1) {
            return false;
        }

        images.delete(Map.of("listing_id", "eq." + listingId), token);
        return true;
    }

    private static List<String> readImagePaths(String response) throws IOException {
        final Object parsed;
        try {
            parsed = Json.parse(response);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Supabase returned an invalid listing image response.", exception);
        }
        if (!(parsed instanceof List)) {
            throw new IOException("Expected listing image rows.");
        }

        Set<String> paths = new LinkedHashSet<>();
        for (Object row : (List<?>) parsed) {
            if (!(row instanceof Map)) {
                throw new IOException("Expected listing image rows.");
            }
            Map<?, ?> values = (Map<?, ?>) row;
            Object storagePath = values.get("storage_path");
            if (!(storagePath instanceof String)) {
                throw new IOException("A listing image has no valid storage path.");
            }
            String path = extractStoragePath((String) storagePath);
            if (path.isBlank()) {
                throw new IOException("A listing image has an invalid storage path.");
            }
            paths.add(path);
        }
        return new ArrayList<>(paths);
    }

    private static String extractStoragePath(String location) throws IOException {
        final URI uri;
        try {
            uri = URI.create(location);
        } catch (IllegalArgumentException exception) {
            throw new IOException("A listing image has an invalid storage URL.", exception);
        }
        String path = location;
        if (uri.isAbsolute()) {
            String urlPath = uri.getPath();
            if (urlPath == null) {
                return "";
            }
            String[] markers = {
                    "/storage/v1/object/public/" + IMAGE_BUCKET + "/",
                    "/storage/v1/object/authenticated/" + IMAGE_BUCKET + "/",
                    "/storage/v1/object/sign/" + IMAGE_BUCKET + "/",
                    "/storage/v1/object/" + IMAGE_BUCKET + "/"
            };
            path = "";
            for (String marker : markers) {
                int markerIndex = urlPath.indexOf(marker);
                if (markerIndex >= 0) {
                    path = urlPath.substring(markerIndex + marker.length());
                    break;
                }
            }
        }

        if (!path.startsWith("listings/") || path.contains("\\")) {
            return "";
        }
        for (String segment : path.split("/", -1)) {
            if (segment.isBlank() || ".".equals(segment) || "..".equals(segment)) {
                return "";
            }
        }
        return path;
    }
}
