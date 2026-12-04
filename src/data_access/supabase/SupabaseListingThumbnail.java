package data_access.supabase;

import java.util.List;
import java.util.Map;

/** The single photo selected by the embedded listing_images query. */
public final class SupabaseListingThumbnail {
    public static final String EMBED = "listing_images(storage_path,is_main)";
    public static final String ORDER = "is_main.desc.nullslast,id.asc";

    private SupabaseListingThumbnail() {
    }

    public static String storagePath(Map<?, ?> listing) {
        Object images = listing.get("listing_images");
        if (!(images instanceof List<?>) || ((List<?>) images).isEmpty()) {
            return null;
        }
        Object thumbnail = ((List<?>) images).get(0);
        if (!(thumbnail instanceof Map<?, ?>)) {
            return null;
        }
        Object path = ((Map<?, ?>) thumbnail).get("storage_path");
        return path instanceof String && !((String) path).isBlank() ? (String) path : null;
    }
}
