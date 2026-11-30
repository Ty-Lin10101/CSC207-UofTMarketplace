package use_case;

/**
 * Thrown by a data access object when it can't reach or use its storage, such as when the
 * network is down. Interactors catch it and show a message instead of crashing.
 *
 * @author Tony Lin
 */
public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** The message interactors show the user. */
    public static final String USER_MESSAGE =
            "Couldn't reach the marketplace. Check your internet connection and try again.";

    /**
     * Creates the exception.
     *
     * @param message what went wrong, for the log
     * @param cause the underlying error, or null
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
