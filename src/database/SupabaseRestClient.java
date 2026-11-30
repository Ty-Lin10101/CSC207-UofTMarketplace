package database;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Small, dependency-free client for Supabase's PostgREST API.
 * The publishable key identifies the application; user access tokens enforce RLS policies.
 */
public final class SupabaseRestClient {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final String baseUrl;
    private final String publishableKey;
    private final HttpClient httpClient;

    public SupabaseRestClient(String projectUrl, String publishableKey) {
        this(projectUrl, publishableKey, HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build());
    }

    SupabaseRestClient(String projectUrl, String publishableKey, HttpClient httpClient) {
        if (projectUrl == null || projectUrl.isBlank()) {
            throw new IllegalArgumentException("The Supabase project URL is required.");
        }
        if (publishableKey == null || publishableKey.isBlank()) {
            throw new IllegalArgumentException("The Supabase publishable key is required.");
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("An HTTP client is required.");
        }

        final URI projectUri = URI.create(projectUrl.trim());
        final String scheme = projectUri.getScheme();
        final boolean secure = "https".equalsIgnoreCase(scheme);
        final boolean localHttp = "http".equalsIgnoreCase(scheme)
                && ("localhost".equalsIgnoreCase(projectUri.getHost())
                || "127.0.0.1".equals(projectUri.getHost())
                || "::1".equals(projectUri.getHost()));
        if ((!secure && !localHttp) || projectUri.getHost() == null
                || projectUri.getRawPath() != null
                && !projectUri.getRawPath().isEmpty() && !"/".equals(projectUri.getRawPath())
                || projectUri.getRawQuery() != null || projectUri.getRawFragment() != null
                || projectUri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Use an HTTPS Supabase project URL.");
        }

        String normalizedUrl = projectUri.toString();
        while (normalizedUrl.endsWith("/")) {
            normalizedUrl = normalizedUrl.substring(0, normalizedUrl.length() - 1);
        }
        this.baseUrl = normalizedUrl;
        this.publishableKey = publishableKey.trim();
        this.httpClient = httpClient;
    }

    /**
     * Creates a client from {@code SUPABASE_URL} and {@code SUPABASE_KEY}.
     *
     * @throws IllegalStateException if either environment variable is missing
     */
    public static SupabaseRestClient fromEnvironment() {
        final String url = System.getenv("SUPABASE_URL");
        final String key = System.getenv("SUPABASE_KEY");
        if (url == null || url.isBlank() || key == null || key.isBlank()) {
            throw new IllegalStateException("Set SUPABASE_URL and SUPABASE_KEY before connecting.");
        }
        return new SupabaseRestClient(url, key);
    }

    /**
     * Reads rows from a table or view.
     *
     * @param table table or view name
     * @param queryParameters PostgREST parameters such as {@code select} and {@code id}
     * @param accessToken the signed-in user's access token, or null for an anonymous request
     * @return the response JSON
     */
    public String select(String table, Map<String, String> queryParameters, String accessToken)
            throws IOException {
        requireIdentifier(table, "table");
        final StringBuilder url = new StringBuilder(baseUrl).append("/rest/v1/").append(table);
        if (queryParameters != null && !queryParameters.isEmpty()) {
            final StringJoiner query = new StringJoiner("&");
            for (Map.Entry<String, String> parameter : queryParameters.entrySet()) {
                if (parameter.getKey() == null || parameter.getValue() == null) {
                    throw new IllegalArgumentException("Query parameter names and values cannot be null.");
                }
                query.add(encode(parameter.getKey()) + "=" + encode(parameter.getValue()));
            }
            url.append('?').append(query);
        }
        return send(url.toString(), null, accessToken);
    }

    /**
     * Calls a PostgreSQL function exposed through Supabase RPC.
     *
     * @param function function name
     * @param arguments named JSON arguments
     * @param accessToken the signed-in user's access token, or null for an anonymous request
     * @return the response JSON
     */
    public String rpc(String function, Map<String, ?> arguments, String accessToken) throws IOException {
        requireIdentifier(function, "function");
        if (arguments == null) {
            throw new IllegalArgumentException("RPC arguments are required; use an empty map for no arguments.");
        }
        return send(baseUrl + "/rest/v1/rpc/" + function, toJson(arguments), accessToken);
    }

    private String send(String url, String jsonBody, String accessToken) throws IOException {
        final HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("apikey", publishableKey)
                .header("Accept", "application/json");
        if (accessToken != null && !accessToken.isBlank()) {
            request.header("Authorization", "Bearer " + accessToken.trim());
        }
        if (jsonBody == null) {
            request.GET();
        }
        else {
            request.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));
        }

        final HttpResponse<String> response;
        try {
            response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Supabase request was interrupted.", exception);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Supabase returned HTTP " + response.statusCode() + ": " + response.body());
        }
        return response.body();
    }

    private static void requireIdentifier(String value, String kind) {
        if (value == null || !value.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("Invalid Supabase " + kind + " name.");
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String toJson(Object value) {
        final StringBuilder json = new StringBuilder();
        appendJson(value, json);
        return json.toString();
    }

    private static void appendJson(Object value, StringBuilder json) {
        if (value == null) {
            json.append("null");
        }
        else if (value instanceof String || value instanceof Character) {
            appendJsonString(value.toString(), json);
        }
        else if (value instanceof Number) {
            final String number = value.toString();
            if (value instanceof Double && !Double.isFinite((Double) value)
                    || value instanceof Float && !Float.isFinite((Float) value)) {
                throw new IllegalArgumentException("JSON numbers must be finite.");
            }
            json.append(number);
        }
        else if (value instanceof Boolean) {
            json.append(value);
        }
        else if (value instanceof Map) {
            json.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                if (!(entry.getKey() instanceof String)) {
                    throw new IllegalArgumentException("JSON object keys must be strings.");
                }
                if (!first) {
                    json.append(',');
                }
                first = false;
                appendJsonString((String) entry.getKey(), json);
                json.append(':');
                appendJson(entry.getValue(), json);
            }
            json.append('}');
        }
        else if (value instanceof Iterable) {
            json.append('[');
            boolean first = true;
            for (Object item : (Iterable<?>) value) {
                if (!first) {
                    json.append(',');
                }
                first = false;
                appendJson(item, json);
            }
            json.append(']');
        }
        else if (value.getClass().isArray()) {
            json.append('[');
            for (int i = 0; i < java.lang.reflect.Array.getLength(value); i++) {
                if (i > 0) {
                    json.append(',');
                }
                appendJson(java.lang.reflect.Array.get(value, i), json);
            }
            json.append(']');
        }
        else {
            throw new IllegalArgumentException("Unsupported JSON value type: " + value.getClass().getName());
        }
    }

    private static void appendJsonString(String value, StringBuilder json) {
        json.append('"');
        for (int i = 0; i < value.length(); i++) {
            final char character = value.charAt(i);
            switch (character) {
                case '"':
                    json.append("\\\"");
                    break;
                case '\\':
                    json.append("\\\\");
                    break;
                case '\b':
                    json.append("\\b");
                    break;
                case '\f':
                    json.append("\\f");
                    break;
                case '\n':
                    json.append("\\n");
                    break;
                case '\r':
                    json.append("\\r");
                    break;
                case '\t':
                    json.append("\\t");
                    break;
                default:
                    if (character < 0x20) {
                        json.append(String.format("\\u%04x", (int) character));
                    }
                    else {
                        json.append(character);
                    }
            }
        }
        json.append('"');
    }
}
