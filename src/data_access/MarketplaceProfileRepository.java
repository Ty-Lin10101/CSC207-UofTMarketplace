package data_access;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import entity.Listing;
import entity.User;
import profile.entity.ProfileDetails;
import profile.entity.ProfileListing;
import profile.entity.PublicProfile;
import profile.use_case.CurrentUser;
import profile.use_case.ProfileReader;
import profile.use_case.ProfileStorageException;
import profile.use_case.ProfileWriter;
import use_case.DataAccessException;

/**
 * Lets the profile use cases read and edit the shared marketplace accounts.
 * A profile's ID is the account's username.
 *
 * @author Tony Lin
 */
public final class MarketplaceProfileRepository implements ProfileReader, ProfileWriter, CurrentUser {
    private final MarketplaceAccounts accounts;

    public MarketplaceProfileRepository(MarketplaceAccounts accounts) {
        this.accounts = accounts;
    }

    @Override
    public String userId() {
        return accounts.getCurrentUsername();
    }

    @Override
    public Optional<PublicProfile> findById(String userId) {
        final User user;
        try {
            user = accounts.getUser(userId);
        }
        catch (DataAccessException exception) {
            throw new ProfileStorageException(DataAccessException.USER_MESSAGE, exception);
        }
        if (user == null) {
            return Optional.empty();
        }
        return Optional.of(toProfile(user));
    }

    @Override
    public Optional<PublicProfile> updateDetails(String userId, ProfileDetails details) {
        synchronized (accounts) {
            final User user;
            try {
                user = accounts.getUser(userId);
            }
            catch (DataAccessException exception) {
                throw new ProfileStorageException(DataAccessException.USER_MESSAGE, exception);
            }
            if (user == null) {
                return Optional.empty();
            }
            // The profile edits one display name; store its first word as the first name.
            final String[] names = details.displayName.split(" ", 2);
            user.setFirstName(names[0]);
            if (names.length > 1) {
                user.setLastName(names[1]);
            }
            else {
                user.setLastName("");
            }
            user.setProfileImage(details.picture);
            user.setBio(details.bio);
            user.setCampus(details.campus);
            try {
                accounts.saveUser(user);
            }
            catch (DataAccessException exception) {
                throw new ProfileStorageException(DataAccessException.USER_MESSAGE, exception);
            }
            return Optional.of(toProfile(user));
        }
    }

    private static PublicProfile toProfile(User user) {
        final List<ProfileListing> listings = new ArrayList<>();
        for (Listing listing : user.getListings()) {
            listings.add(new ProfileListing(String.valueOf(listing.getId()), listing.getName(),
                    listing.getPrice(), listing.getStatus() == Listing.Status.Active));
        }
        return new PublicProfile(user.getUsername(), toDetails(user), user.getUserRating(), listings);
    }

    private static ProfileDetails toDetails(User user) {
        String name = (text(user.getFirstName()) + " " + text(user.getLastName())).trim();
        if (name.isEmpty()) {
            name = user.getUsername();
        }
        String campus = text(user.getCampus());
        if (!ProfileDetails.CAMPUSES.contains(campus)) {
            campus = ProfileDetails.CAMPUSES.get(0);
        }
        return new ProfileDetails(name, text(user.getProfileImage()), text(user.getBio()), campus);
    }

    private static String text(String value) {
        if (value == null) {
            return "";
        }
        return value;
    }
}
