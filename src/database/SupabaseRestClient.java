package database;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Small, dependency-free client for Supabase's table, RPC, and Storage APIs.
 * The publishable key identifies the application; user access tokens enforce RLS policies.
 */
public final class SupabaseRestClient implements SupabaseTableOperations {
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
     * Creates a client from {@code SUPABASE_URL} and {@code SUPABASE_KEY}, falling back
     * to a {@code .env} file in the process working directory.
     *
     * @throws IllegalStateException if either setting is missing or the .env file cannot be read
     */
    public static SupabaseRestClient fromEnvironment() {
        return fromEnvironment(System.getenv(), Path.of(".env"));
    }

    public SupabaseUserSession createUserSession() {
        return new SupabaseUserSession(baseUrl, publishableKey);
    }

    static SupabaseRestClient fromEnvironment(Map<String, String> environment, Path dotEnvFile) {
        String url = environment.get("SUPABASE_URL");
        String key = environment.get("SUPABASE_KEY");
        if (isBlank(url) || isBlank(key)) {
            final Map<String, String> fileValues;
            try {
                fileValues = readDotEnv(dotEnvFile);
            }
            catch (IOException exception) {
                throw new IllegalStateException("Could not read the .env file in the working directory.", exception);
            }
            if (isBlank(url)) {
                url = fileValues.get("SUPABASE_URL");
            }
            if (isBlank(key)) {
                key = fileValues.get("SUPABASE_KEY");
            }
        }
        if (url == null || url.isBlank() || key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "Set SUPABASE_URL and SUPABASE_KEY in the environment or a .env file in the working directory.");
        }
        return new SupabaseRestClient(url, key);
    }

    static Map<String, String> readDotEnv(Path file) throws IOException {
        if (!Files.exists(file)) {
            return Map.of();
        }

        final Map<String, String> values = new HashMap<>();
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (i == 0 && line.startsWith("\uFEFF")) {
                line = line.substring(1).trim();
            }
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).trim();
            }

            final int separator = line.indexOf('=');
            if (separator <= 0) {
                throw new IllegalArgumentException("Invalid .env entry on line " + (i + 1) + ".");
            }
            final String name = line.substring(0, separator).trim();
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                throw new IllegalArgumentException("Invalid .env variable name on line " + (i + 1) + ".");
            }
            if (!"SUPABASE_URL".equals(name) && !"SUPABASE_KEY".equals(name)) {
                continue;
            }

            String value = line.substring(separator + 1).trim();
            if (value.startsWith("\"") || value.startsWith("'")) {
                final char quote = value.charAt(0);
                final int closingQuote = value.indexOf(quote, 1);
                if (closingQuote < 0 || !value.substring(closingQuote + 1).trim().matches("(#.*)?")) {
                    throw new IllegalArgumentException("Invalid quoted .env value on line " + (i + 1) + ".");
                }
                value = value.substring(1, closingQuote);
            }
            else {
                final int comment = value.indexOf(" #");
                if (comment >= 0) {
                    value = value.substring(0, comment).trim();
                }
            }
            values.put(name, value);
        }
        return values;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Reads rows from a table or view.
     *
     * @param table table or view name
     * @param queryParameters PostgREST parameters such as {@code select} and {@code id}
     * @param accessToken the signed-in user's access token, or null for an anonymous request
     * @return the response JSON
     */
    @Override
    public String select(String table, Map<String, String> queryParameters, String accessToken)
            throws IOException {
        return request(tableUrl(table, queryParameters), "GET", null, accessToken, null);
    }

    /**
     * Inserts one row and returns the inserted row as JSON.
     */
    @Override
    public String insert(String table, Map<String, ?> values, String accessToken) throws IOException {
        requireValues(values);
        return request(tableUrl(table, null), "POST", toJson(values), accessToken, "return=representation");
    }

    /**
     * Updates matching rows and returns them as JSON. At least one filter is required.
     */
    @Override
    public String update(String table, Map<String, ?> values, Map<String, String> filters, String accessToken)
            throws IOException {
        requireValues(values);
        requireFilters(filters);
        return request(tableUrl(table, filters), "PATCH", toJson(values), accessToken, "return=representation");
    }

    /**
     * Deletes matching rows and returns them as JSON. At least one filter is required.
     */
    @Override
    public String delete(String table, Map<String, String> filters, String accessToken) throws IOException {
        requireFilters(filters);
        return request(tableUrl(table, filters), "DELETE", null, accessToken, "return=representation");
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
        return request(baseUrl + "/rest/v1/rpc/" + function, "POST", toJson(arguments), accessToken, null);
    }

    public void uploadStorageObject(String bucket, String path, byte[] content, String contentType,
                                    String accessToken) throws IOException {
        send(storageUrl(bucket) + "/" + encodeStoragePath(path), "POST",
                HttpRequest.BodyPublishers.ofByteArray(content), contentType, accessToken, null);
    }

    public String publicStorageUrl(String bucket, String path) {
        requireIdentifier(bucket.replace('-', '_'), "bucket");
        return baseUrl + "/storage/v1/object/public/" + bucket + "/" + encodeStoragePath(path);
    }

    public void deleteStorageObjects(String bucket, List<String> paths, String accessToken) throws IOException {
        request(storageUrl(bucket), "DELETE", toJson(Map.of("prefixes", paths)), accessToken, null);
    }

    private String storageUrl(String bucket) {
        requireIdentifier(bucket.replace('-', '_'), "bucket");
        return baseUrl + "/storage/v1/object/" + bucket;
    }

    private static String encodeStoragePath(String path) {
        StringJoiner encoded = new StringJoiner("/");
        for (String segment : path.split("/", -1)) {
            encoded.add(encode(segment));
        }
        return encoded.toString();
    }

    private String tableUrl(String table, Map<String, String> queryParameters) {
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
        return url.toString();
    }

    private static void requireValues(Map<String, ?> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("At least one row value is required.");
        }
    }

    private static void requireFilters(Map<String, String> filters) {
        if (filters == null || filters.isEmpty()) {
            throw new IllegalArgumentException("At least one filter is required for this operation.");
        }
    }

    private String request(String url, String method, String jsonBody, String accessToken, String prefer)
            throws IOException {
        return send(url, method, jsonBody == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8),
                jsonBody == null ? null : "application/json", accessToken, prefer);
    }

    private String send(String url, String method, HttpRequest.BodyPublisher body, String contentType,
                        String accessToken, String prefer) throws IOException {
        final HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("apikey", publishableKey)
                .header("Accept", "application/json");
        if (accessToken != null && !accessToken.isBlank()) {
            request.header("Authorization", "Bearer " + accessToken.trim());
        }
        if (prefer != null) {
            request.header("Prefer", prefer);
        }
        if (contentType != null) {
            request.header("Content-Type", contentType);
        }
        request.method(method, body);

        final HttpResponse<String> response;
        try {
            response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Supabase request was interrupted.", exception);
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RequestException(response.statusCode(), response.body());
        }
        return response.body();
    }

    public static final class RequestException extends IOException {
        private final int statusCode;
        private final String responseBody;

        private RequestException(int statusCode, String response) {
            super("Supabase returned HTTP " + statusCode + ": " + response);
            this.statusCode = statusCode;
            this.responseBody = response;
        }

        public String getResponseBody() {
            return responseBody;
        }

        public int getStatusCode() {
            return statusCode;
        }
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
