package data_access.supabase;

import java.io.IOException;
import java.util.Map;

/**
 * Sends one HTTP request. Separated from the client so tests can answer without a network.
 *
 * @author Tony Lin
 */
public interface HttpTransport {
    /**
     * Sends a request.
     *
     * @param method GET, POST, PATCH or DELETE
     * @param url the full URL
     * @param headers request headers
     * @param body the request body, or null
     * @return the status code and body
     * @throws IOException if the request couldn't be sent
     */
    Response send(String method, String url, Map<String, String> headers, byte[] body) throws IOException;

    /** An HTTP response. */
    final class Response {
        private final int status;
        private final String body;

        /**
         * Creates a response.
         *
         * @param status the status code
         * @param body the body text
         */
        public Response(int status, String body) {
            this.status = status;
            this.body = body;
        }

        public int getStatus() {
            return status;
        }

        public String getBody() {
            return body;
        }
    }
}
