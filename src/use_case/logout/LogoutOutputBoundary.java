package use_case.logout;

public interface LogoutOutputBoundary {
    /**
     * Shows the signed-out screen.
     *
     * @param username who was signed out
     */
    void prepareSuccessView(String username);
}
