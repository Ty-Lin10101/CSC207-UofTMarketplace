package app;

import java.util.Locale;

/**
 * Where the shared marketplace lives. The URL and publishable key are public by design:
 * Supabase expects them to ship inside apps, and the database's row level security decides
 * what they can do. Override them with the {@code SUPABASE_URL} and {@code SUPABASE_KEY}
 * environment variables, or set {@code MARKETPLACE_OFFLINE=true} (or run with
 * {@code -Dmarketplace.offline=true}) to use the offline demo instead.
 *
 * @author Tony Lin
 */
final class SupabaseSettings {
    private static final String DEFAULT_URL = "https://yefuhfiahfugkxwznrth.supabase.co";
    private static final String DEFAULT_KEY = "sb_publishable_ml29KQtA8hegThXIyzmWbw_FzRAIlt-";

    private SupabaseSettings() {
    }

    static String url() {
        return valueOr(System.getenv("SUPABASE_URL"), DEFAULT_URL);
    }

    static String key() {
        return valueOr(System.getenv("SUPABASE_KEY"), DEFAULT_KEY);
    }

    static boolean offline() {
        String flag = System.getProperty("marketplace.offline");
        if (flag == null) {
            flag = System.getenv("MARKETPLACE_OFFLINE");
        }
        return flag != null && ("true".equals(flag.trim().toLowerCase(Locale.ROOT)) || "1".equals(flag.trim()));
    }

    private static String valueOr(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
