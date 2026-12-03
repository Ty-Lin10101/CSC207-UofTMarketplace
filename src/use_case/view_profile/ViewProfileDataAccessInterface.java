package use_case.view_profile;

import Entities.User;

import java.io.IOException;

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
     * @return the user with their listings, or null if the account doesn't exist
     * @throws IOException if the database can't be reached
     */
    User getUser(String username) throws IOException;

    /**
     * Returns the signed-in username.
     *
     * @return the username, or null when nobody is signed in
     */
    String getCurrentUsername();
}
