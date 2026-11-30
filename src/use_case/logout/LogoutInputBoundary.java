package use_case.logout;

/**
 * Signs the current user out.
 *
 * @author Tony Lin
 */
public interface LogoutInputBoundary {
    /** Signs the current user out. */
    void execute();
}
