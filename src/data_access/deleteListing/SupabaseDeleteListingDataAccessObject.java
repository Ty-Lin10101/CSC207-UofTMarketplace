package data_access.deleteListing;

import data_access.supabase.Json;
import data_access.supabase.MarketplaceSession;
import database.SupabaseTable;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import use_case.deleteListing.DeleteListingDataAccessInterface;

/**
 * Deletes only rows authorized by Supabase RLS. The listings table must have an owner-delete policy,
 * and bookmark rows should reference listings with ON DELETE CASCADE.
 */
public final class SupabaseDeleteListingDataAccessObject implements DeleteListingDataAccessInterface {
    private final SupabaseTable listings;
    private final MarketplaceSession session;

    public SupabaseDeleteListingDataAccessObject(SupabaseTable listings, MarketplaceSession session) {
        if (listings == null || session == null) {
            throw new IllegalArgumentException("The listings table and user session are required.");
        }
        this.listings = listings;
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

        String response = listings.delete(Map.of("id", "eq." + listingId), session.getAccessToken());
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
        return deletedRows.size() == 1;
    }
}
