package database;

import java.io.IOException;
import java.util.Map;

/** Run manually with the team's .env to check the bookmark schema without reading user records. */
public final class SupabaseConnectionCheck {
    public static void main(String[] args) throws IOException {
        SupabaseTableOperations client = SupabaseRestClient.fromEnvironment();
        checkTable(client, "profiles", "id,username");
        checkTable(client, "listings", "id,name,price");
        checkTable(client, "bookmarks", "user_id,listing_id,created_at,listings!inner(id,name,price)");
        System.out.println("Connected to Supabase and verified the bookmark queries.");
    }

    private static void checkTable(SupabaseTableOperations client, String table, String columns) throws IOException {
        new SupabaseTable(client, table).select(Map.of("select", columns, "limit", "0"), null);
    }
}
