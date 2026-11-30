package data_access.supabase;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Answers requests like a Supabase project would, without a network. Records every request. */
final class FakeSupabase implements HttpTransport {
    static final String URL = "https://demo.supabase.co";

    private final Map<String, Response> answers = new LinkedHashMap<>();
    final List<Sent> sent = new ArrayList<>();
    boolean offline;

    /**
     * Answers requests whose method and path start with the given text.
     *
     * @param methodAndPath such as "POST /rest/v1/rpc/log_in"
     * @param status the status to return
     * @param body the body to return
     */
    void answer(String methodAndPath, int status, String body) {
        answers.put(methodAndPath, new Response(status, body));
    }

    SupabaseClient client(String key) {
        return new SupabaseClient(URL + "/", key, this);
    }

    Sent last(String methodAndPath) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            if ((sent.get(i).method + " " + sent.get(i).path()).startsWith(methodAndPath)) {
                return sent.get(i);
            }
        }
        throw new AssertionError("No request matching " + methodAndPath + " in " + sent);
    }

    @Override
    public Response send(String method, String url, Map<String, String> headers, byte[] body) throws IOException {
        final Sent request = new Sent(method, url, headers, body);
        sent.add(request);
        if (offline) {
            throw new IOException("No route to host");
        }
        Response best = null;
        int bestLength = -1;
        final String key = method + " " + request.path();
        for (Map.Entry<String, Response> answer : answers.entrySet()) {
            if (key.startsWith(answer.getKey()) && answer.getKey().length() > bestLength) {
                best = answer.getValue();
                bestLength = answer.getKey().length();
            }
        }
        if (best == null) {
            return new Response(404, "{\"message\":\"No fake answer for " + key + "\"}");
        }
        return best;
    }

    /** One recorded request. */
    static final class Sent {
        final String method;
        final String url;
        final Map<String, String> headers;
        final byte[] body;

        Sent(String method, String url, Map<String, String> headers, byte[] body) {
            this.method = method;
            this.url = url;
            this.headers = headers;
            this.body = body;
        }

        String path() {
            return url.substring(URL.length());
        }

        Map<?, ?> json() {
            return (Map<?, ?>) Json.parse(new String(body, StandardCharsets.UTF_8));
        }

        @Override
        public String toString() {
            return method + " " + path();
        }
    }
}
