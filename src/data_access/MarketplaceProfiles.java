package data_access;

import Entities.User;
import Entities.UserProfile;
import use_case.edit_profile.EditProfileDataAccessInterface;
import use_case.view_profile.ViewProfileDataAccessInterface;

import java.io.IOException;

/**
 * Presents the marketplace accounts to the View Profile and Edit Profile use cases.
 */
public final class MarketplaceProfiles implements ViewProfileDataAccessInterface, EditProfileDataAccessInterface {
    private final InMemoryMarketplaceDataAccessObject store;

    public MarketplaceProfiles(InMemoryMarketplaceDataAccessObject store) {
        this.store = store;
    }

    @Override
    public String getCurrentUsername() {
        return store.getCurrentUsername();
    }

    @Override
    public User getUser(String username) {
        if (username == null) {
            return null;
        }
        return store.getUser(username);
    }

    @Override
    public boolean updateProfile(String username, UserProfile updated) throws IOException {
        User user = store.getUser(username);
        if (user == null || updated == null || !username.equals(store.getCurrentUsername())) {
            return false;
        }
        user.setFirstName(updated.getFirstName());
        user.setLastName(updated.getLastName());
        user.setProfileImage(updated.getProfileImage());
        user.setBio(updated.getBio());
        user.setCampus(updated.getCampus());
        return true;
    }
}