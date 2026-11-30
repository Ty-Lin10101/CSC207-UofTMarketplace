package use_case.logout;

public interface LogoutDataAccessInterface {
    /**
     * Returns who is signed in.
     *
     * @return the username, or null if nobody is
     */
    String getCurrentUsername();

    /**
     * Changes who is signed in.
     *
     * @param username the username, or null to sign out
     */
    void setCurrentUsername(String username);
}
