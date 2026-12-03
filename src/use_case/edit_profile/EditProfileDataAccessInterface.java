package use_case.edit_profile;

import Entities.User;
import Entities.UserProfile;

import java.io.IOException;

/**
 * What the Edit Profile use case needs from storage.
 *
 * @author Tony Lin
 */
public interface EditProfileDataAccessInterface {
    /**
     * Finds an account by username.
     *
     * @param username the username
     * @return the user, or null if the account doesn't exist
     * @throws IOException if the database can't be reached
     */
    User getUser(String username) throws IOException;

    /**
     * Returns the signed-in username.
     *
     * @return the username, or null when nobody is signed in
     */
    String getCurrentUsername();

    /**
     * Replaces only the editable profile fields of an existing account. Never creates an account.
     *
     * @param username whose profile to update
     * @param profile the new name, picture, bio and campus
     * @return false if the account no longer exists
     * @throws IOException if the profile couldn't be saved
     */
    boolean updateProfile(String username, UserProfile profile) throws IOException;
}
