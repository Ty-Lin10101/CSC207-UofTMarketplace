package use_case.view_profile;

import Entities.User;

/**
 * What the View Profile use case needs from storage.
 *
 * @author Tony Lin
 */
public interface ViewProfileDataAccessInterface {
    /**
     * Finds an account by username.
     *
     * @param username the username
     * @return the user, or null if the account doesn't exist
     */
    User getUser(String username);

    /**
     * Returns the signed-in username.
     *
     * @return the username, or null when nobody is signed in
     */
    String getCurrentUsername();
}
