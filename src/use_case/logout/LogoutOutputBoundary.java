package use_case.logout;

/**
 * Shows the signed-out screen.
 *
 * @author Tony Lin
 */
public interface LogoutOutputBoundary {
    /**
     * Shows the signed-out screen.
     *
     * @param username who was signed out
     */
    void prepareSuccessView(String username);
}
