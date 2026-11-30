package data_access.supabase;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Talks to a Supabase project's REST API (PostgREST) and Storage with its publishable key.
 * The publishable key is meant to ship inside apps; what it can do is limited by the
 * database's row level security and the grants on each table and function.
 *
 * @author Tony Lin
 */
public final class SupabaseClient {
    private static final int FIRST_ERROR_STATUS = 400;
    private static final String JSON = "application/json";

    private final String baseUrl;
    private final String apiKey;
    private final HttpTransport transport;

    /**
     * Creates a client.
     *
     * @param projectUrl the project URL, such as https://abc.supabase.co
     * @param apiKey the publishable (or legacy anon) key
     * @param transport sends the requests
     */
    public SupabaseClient(String projectUrl, String apiKey, HttpTransport transport) {
        if (projectUrl == null || projectUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("A Supabase URL and key are required.");
        }
        String url = projectUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        this.baseUrl = url;
        this.apiKey = apiKey.trim();
        this.transport = transport;
    }

    /**
     * Reads rows from a table.
     *
     * @param table the table name
     * @param query PostgREST query parameters, such as {@code select=*&id=eq.3}, already encoded
     * @return the parsed JSON array
     * @throws IOException if the request fails
     */
    public Object select(String table, String query) throws IOException {
        return request("GET", baseUrl + "/rest/v1/" + table + "?" + query, null, JSON);
    }

    /**
     * Calls a database function.
     *
     * @param function the function name
     * @param arguments named arguments
     * @return the parsed JSON result, or null if the function returns nothing
     * @throws IOException if the request fails or the function raises an error
     */
    public Object rpc(String function, Map<String, Object> arguments) throws IOException {
        return rpc(function, arguments, null);
    }

    /**
     * Calls a database function that returns rows, choosing the columns to return.
     *
     * @param function the function name
     * @param arguments named arguments
     * @param query extra query parameters such as {@code select=...}, already encoded, or null
     * @return the parsed JSON result
     * @throws IOException if the request fails or the function raises an error
     */
    public Object rpc(String function, Map<String, Object> arguments, String query) throws IOException {
        String url = baseUrl + "/rest/v1/rpc/" + function;
        if (query != null && !query.isEmpty()) {
            url += "?" + query;
        }
        return request("POST", url, Json.write(arguments).getBytes(StandardCharsets.UTF_8), JSON);
    }

    /**
     * Uploads a file to a public Storage bucket.
     *
     * @param bucket the bucket
     * @param objectPath the path inside the bucket
     * @param content the file's bytes
     * @param contentType the file's media type
     * @return the file's public URL
     * @throws IOException if the upload fails
     */
    public String upload(String bucket, String objectPath, byte[] content, String contentType) throws IOException {
        request("POST", baseUrl + "/storage/v1/object/" + bucket + "/" + objectPath, content, contentType);
        return publicUrl(bucket, objectPath);
    }

    /**
     * Returns the public URL of a file in a public bucket.
     *
     * @param bucket the bucket
     * @param objectPath the path inside the bucket
     * @return the URL
     */
    public String publicUrl(String bucket, String objectPath) {
        return baseUrl + "/storage/v1/object/public/" + bucket + "/" + objectPath;
    }

    /**
     * Encodes a value for a URL query string.
     *
     * @param value the value
     * @return the encoded value
     */
    public static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private Object request(String method, String url, byte[] body, String contentType) throws IOException {
        final Map<String, String> headers = new LinkedHashMap<>();
        headers.put("apikey", apiKey);
        if (apiKey.startsWith("eyJ")) {
            // Legacy anon keys are JWTs and also go in the Authorization header.
            headers.put("Authorization", "Bearer " + apiKey);
        }
        headers.put("Accept", JSON);
        if (body != null) {
            headers.put("Content-Type", contentType);
        }
        final HttpTransport.Response response = transport.send(method, url, headers, body);
        final String text = response.getBody();
        if (response.getStatus() >= FIRST_ERROR_STATUS) {
            throw new SupabaseException(response.getStatus(), errorMessage(text));
        }
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Json.parse(text);
        }
        catch (IllegalArgumentException exception) {
            throw new IOException("Supabase sent a response that isn't JSON.", exception);
        }
    }

    private static String errorMessage(String body) {
        String message = "Supabase request failed.";
        if (body != null && !body.isBlank()) {
            try {
                final Object parsed = Json.parse(body);
                if (parsed instanceof Map) {
                    final Object text = ((Map<?, ?>) parsed).get("message");
                    if (text != null) {
                        message = text.toString();
                    }
                }
            }
            catch (IllegalArgumentException exception) {
                message = body.length() > 200 ? body.substring(0, 200) : body;
            }
        }
        return message;
    }

    /** A request Supabase answered with an error status. */
    public static final class SupabaseException extends IOException {
        private static final long serialVersionUID = 1L;
        private static final int UNAUTHORIZED = 401;

        private final int status;

        /**
         * Creates the exception.
         *
         * @param status the HTTP status
         * @param message Supabase's error message
         */
        public SupabaseException(int status, String message) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            return status;
        }

        /**
         * Returns whether Supabase rejected the request because of the data, such as a
         * taken username, rather than a connection or permission problem.
         *
         * @return true for a client error other than an authorization failure
         */
        public boolean isRejection() {
            return status >= FIRST_ERROR_STATUS && status < 500 && status != UNAUTHORIZED
                    && !getMessage().toLowerCase(Locale.ROOT).contains("api key");
        }
    }
}
