package data_access.supabase;

import use_case.CurrentUserDataAccessInterface;

/**
 * The profile and user access token supplied by login. Make a new session on account changes.
 */
public final class MarketplaceSession implements CurrentUserDataAccessInterface {
    private final String profileId;
    private final String username;
    private final String accessToken;

    public MarketplaceSession(String profileId, String username, String accessToken) {
        this.profileId = profileId;
        this.username = username;
        this.accessToken = accessToken;
    }

    public boolean isSignedIn() {
        return profileId != null && !profileId.isBlank() && username != null && !username.isBlank()
                && accessToken != null && !accessToken.isBlank();
    }

    @Override
    public String getCurrentUsername() {
        if (isSignedIn()) {
            return username;
        }
        return null;
    }

    public String getProfileId() {
        return profileId;
    }

    public String getAccessToken() {
        return accessToken;
    }
}
