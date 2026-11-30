package data_access.supabase;

import database.SupabaseRestClient;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import use_case.CurrentUserDataAccessInterface;

/** One marketplace login. The database resolves ownership from its session token. */
public final class MarketplaceSession implements CurrentUserDataAccessInterface {
    private final SupabaseRestClient client;
    private final String username;
    private final UUID token;

    public MarketplaceSession(SupabaseRestClient client, String username, UUID token) {
        this.client = client;
        this.username = username;
        this.token = token;
    }

    public boolean isSignedIn() {
        return token != null && username != null && !username.isBlank();
    }

    @Override
    public String getCurrentUsername() {
        if (isSignedIn()) {
            return username;
        }
        return null;
    }

    Object call(String function, Map<String, ?> values) throws IOException {
        if (!isSignedIn()) {
            throw new IOException("Sign in to the marketplace first.");
        }
        Map<String, Object> arguments = new LinkedHashMap<>(values);
        arguments.put("p_token", token.toString());
        String response = client.rpc(function, arguments, null);
        if (response.isBlank()) {
            return null;
        }
        try {
            return Json.parse(response);
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid database response.", exception);
        }
    }

    List<Map<?, ?>> rows(String function, Map<String, ?> values) throws IOException {
        Object response = call(function, values);
        if (!(response instanceof List)) {
            throw new IOException("Expected database rows.");
        }
        List<Map<?, ?>> rows = new ArrayList<>();
        for (Object row : (List<?>) response) {
            if (!(row instanceof Map)) {
                throw new IOException("Expected a database row.");
            }
            rows.add((Map<?, ?>) row);
        }
        return rows;
    }
}
