package data_access;

import entity.User;

/**
 * What the profile adapter needs from either marketplace store.
 *
 * @author Tony Lin
 */
public interface MarketplaceAccounts {
    /**
     * Returns who is signed in.
     *
     * @return the username, or null
     */
    String getCurrentUsername();

    /**
     * Finds a user with their listings and reviews.
     *
     * @param username the username
     * @return the user, or null if there is no such account
     */
    User getUser(String username);

    /**
     * Saves the signed-in user's editable details and bookmarks.
     *
     * @param user the user
     */
    void saveUser(User user);
}
