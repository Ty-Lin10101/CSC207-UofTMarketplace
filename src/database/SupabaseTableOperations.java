package database;

import java.io.IOException;
import java.util.Map;

/**
 * Table operations required by a table-bound data access helper.
 */
public interface SupabaseTableOperations {
    String select(String table, Map<String, String> queryParameters, String accessToken) throws IOException;

    String insert(String table, Map<String, ?> values, String accessToken) throws IOException;

    String update(String table, Map<String, ?> values, Map<String, String> filters, String accessToken)
            throws IOException;

    String delete(String table, Map<String, String> filters, String accessToken) throws IOException;
}
