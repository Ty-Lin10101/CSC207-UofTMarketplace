package database;

import Entities.User;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Holds the current Supabase Auth session and signs in or out through Supabase Auth.
 */
public final class SupabaseUserSession {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final String baseUrl;
    private final String publishableKey;
    private final HttpClient httpClient;
    private String accessToken;
    private String userId;
    private String email;
    private User currentUser;
    private String currentUsername;

    public SupabaseUserSession(String projectUrl, String publishableKey) {
        this(projectUrl, publishableKey, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    SupabaseUserSession(String projectUrl, String publishableKey, HttpClient httpClient) {
        if (projectUrl == null || projectUrl.isBlank()) {
            throw new IllegalArgumentException("The Supabase project URL is required.");
        }
        if (publishableKey == null || publishableKey.isBlank()) {
            throw new IllegalArgumentException("The Supabase publishable key is required.");
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("An HTTP client is required.");
        }

        URI projectUri = URI.create(projectUrl.trim());
        String scheme = projectUri.getScheme();
        boolean secure = "https".equalsIgnoreCase(scheme);
        boolean localHttp = "http".equalsIgnoreCase(scheme)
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

    public synchronized void signIn(String email, String password) throws IOException {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("An email is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("A password is required.");
        }

        clear();
        String body = "{\"email\":" + jsonString(email.trim())
                + ",\"password\":" + jsonString(password) + "}";
        HttpResponse<String> response = send(
                baseUrl + "/auth/v1/token?grant_type=password", body, null);
        requireSuccess(response);

        establishSession(response);
    }

    public synchronized void signUp(String email, String password) throws IOException {
        signUp(email, password, Map.of());
    }

    public synchronized void signUp(String email, String password, Map<String, String> userMetadata)
            throws IOException {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("An email is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("A password is required.");
        }
        if (userMetadata == null) {
            throw new IllegalArgumentException("User metadata is required.");
        }

        clear();
        String body = "{\"email\":" + jsonString(email.trim())
                + ",\"password\":" + jsonString(password)
                + ",\"data\":" + jsonObject(userMetadata) + "}";
        HttpResponse<String> response = send(baseUrl + "/auth/v1/signup", body, null);
        requireSuccess(response);

        String newAccessToken = readStringField(response.body(), "access_token");
        if (newAccessToken == null || newAccessToken.isBlank()) {
            throw new IOException("Supabase email confirmation is enabled. Disable it to sign up in this app.");
        }
        establishSession(response);
    }

    private void establishSession(HttpResponse<String> response) throws IOException {
        String newAccessToken = readStringField(response.body(), "access_token");
        String newUserId = readStringField(response.body(), "id");
        String newEmail = readStringField(response.body(), "email");
        if (newAccessToken == null || newAccessToken.isBlank()
                || newUserId == null || newUserId.isBlank()) {
            throw new IOException("Supabase Auth returned an incomplete session.");
        }

        accessToken = newAccessToken;
        userId = newUserId;
        this.email = newEmail;
    }

    public synchronized void signOut() throws IOException {
        if (accessToken == null) {
            clear();
            return;
        }

        try {
            HttpResponse<String> response = send(
                    baseUrl + "/auth/v1/logout", null, accessToken);
            requireSuccess(response);
        }
        finally {
            clear();
        }
    }

    public synchronized boolean isSignedIn() {
        return accessToken != null;
    }

    public synchronized Optional<String> accessToken() {
        return Optional.ofNullable(accessToken);
    }

    public synchronized Optional<String> userId() {
        return Optional.ofNullable(userId);
    }

    public synchronized Optional<String> email() {
        return Optional.ofNullable(email);
    }

    private HttpResponse<String> send(String url, String body, String bearerToken)
            throws IOException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("apikey", publishableKey)
                .header("Accept", "application/json");
        if (bearerToken != null) {
            request.header("Authorization", "Bearer " + bearerToken);
        }
        if (body == null) {
            request.POST(HttpRequest.BodyPublishers.noBody());
        }
        else {
            request.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        }

        try {
            return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }
        catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Supabase Auth request was interrupted.", exception);
        }
    }

    private static void requireSuccess(HttpResponse<String> response) throws IOException {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new AuthResponseException(response.statusCode());
        }
    }

    public static final class AuthResponseException extends IOException {
        private final int statusCode;

        private AuthResponseException(int statusCode) {
            super("Supabase Auth returned HTTP " + statusCode + ".");
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }

    public synchronized String getAccessToken() {
        return accessToken;
    }
    public User getCurrentUser() {
        return currentUser;
    }

    public synchronized void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
        this.currentUsername = currentUser != null ? currentUser.getUsername() : null;

    }
    public synchronized String getCurrentUsername() {
        return currentUsername;
    }

    public synchronized void setCurrentUsername(String currentUsername) {
        this.currentUsername = currentUsername;
        if (currentUsername == null) {
            this.currentUser = null;
        }
    }

    public synchronized void clear() {
        accessToken = null;
        userId = null;
        email = null;
        currentUser = null;
        currentUsername = null;
    }

    private static String readStringField(String json, String field) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(field)
                + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? decodeJsonString(matcher.group(1)) : null;
    }

    private static String decodeJsonString(String value) {
        StringBuilder decoded = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character != '\\') {
                decoded.append(character);
                continue;
            }

            char escaped = value.charAt(++i);
            switch (escaped) {
                case '"':
                case '\\':
                case '/':
                    decoded.append(escaped);
                    break;
                case 'b':
                    decoded.append('\b');
                    break;
                case 'f':
                    decoded.append('\f');
                    break;
                case 'n':
                    decoded.append('\n');
                    break;
                case 'r':
                    decoded.append('\r');
                    break;
                case 't':
                    decoded.append('\t');
                    break;
                case 'u':
                    if (i + 4 >= value.length()) {
                        throw new IllegalArgumentException("Invalid JSON escape in Supabase Auth response.");
                    }
                    decoded.append((char) Integer.parseInt(value.substring(i + 1, i + 5), 16));
                    i += 4;
                    break;
                default:
                    throw new IllegalArgumentException("Invalid JSON escape in Supabase Auth response.");
            }
        }
        return decoded.toString();
    }

    private static String jsonString(String value) {
        StringBuilder escaped = new StringBuilder(value.length() + 2).append('"');
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"':
                    escaped.append("\\\"");
                    break;
                case '\\':
                    escaped.append("\\\\");
                    break;
                case '\b':
                    escaped.append("\\b");
                    break;
                case '\f':
                    escaped.append("\\f");
                    break;
                case '\n':
                    escaped.append("\\n");
                    break;
                case '\r':
                    escaped.append("\\r");
                    break;
                case '\t':
                    escaped.append("\\t");
                    break;
                default:
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    }
                    else {
                        escaped.append(character);
                    }
            }
        }
        return escaped.append('"').toString();
    }

    private static String jsonObject(Map<String, String> values) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                throw new IllegalArgumentException("User metadata keys and values cannot be null.");
            }
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append(jsonString(entry.getKey())).append(':').append(jsonString(entry.getValue()));
        }
        return json.append('}').toString();
    }
}
