package database;

import java.io.IOException;
import java.util.Map;

/**
 * Convenience wrapper that binds a Supabase REST client to one table.
 */
public final class SupabaseTable {
    private final SupabaseTableOperations operations;
    private final String table;

    public SupabaseTable(SupabaseTableOperations operations, String table) {
        if (operations == null) {
            throw new IllegalArgumentException("Table operations are required.");
        }
        if (table == null || !table.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("Invalid Supabase table name.");
        }
        this.operations = operations;
        this.table = table;
    }

    public String select(Map<String, String> queryParameters, String accessToken) throws IOException {
        return operations.select(table, queryParameters, accessToken);
    }

    public String insert(Map<String, ?> values, String accessToken) throws IOException {
        return operations.insert(table, values, accessToken);
    }

    public String update(Map<String, ?> values, Map<String, String> filters, String accessToken)
            throws IOException {
        return operations.update(table, values, filters, accessToken);
    }

    public String delete(Map<String, String> filters, String accessToken) throws IOException {
        return operations.delete(table, filters, accessToken);
    }
}
