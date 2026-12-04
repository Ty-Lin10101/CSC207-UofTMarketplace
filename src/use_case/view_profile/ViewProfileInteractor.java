package use_case.view_profile;

import Entities.Listing;
import Entities.Review;
import Entities.User;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Use Case 3, View Profile: retrieves an existing account's public profile and presents
 * its display name, picture, bio, campus, rating and active listings.
 *
 * @author Tony Lin
 */
public class ViewProfileInteractor implements ViewProfileInputBoundary {
    /** Extension 2a: the account no longer exists. */
    public static final String USER_UNAVAILABLE = "This user is no longer available";
    /** Shown when the database can't be reached. */
    public static final String LOAD_FAILED = "Unable to load profile. Please try again.";

    private final ViewProfileDataAccessInterface dataAccess;
    private final ViewProfileOutputBoundary presenter;

    public ViewProfileInteractor(ViewProfileDataAccessInterface dataAccess, ViewProfileOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void viewOwnProfile() {
        final String current = dataAccess.getCurrentUsername();
        if (current == null || current.isBlank()) {
            presenter.prepareFailView("Log in to view your profile.");
            return;
        }
        execute(new ViewProfileInputData(current));
    }

    @Override
    public void execute(ViewProfileInputData inputData) {
        String username = null;
        if (inputData != null) {
            username = inputData.getUsername();
        }
        User user = null;
        if (username != null && !username.isBlank()) {
            try {
                user = dataAccess.getUser(username);
            }
            catch (IOException exception) {
                presenter.prepareFailView(LOAD_FAILED);
                return;
            }
        }
        if (user == null) {
            presenter.prepareFailView(USER_UNAVAILABLE);
            return;
        }
        final boolean own = user.getUsername().equals(dataAccess.getCurrentUsername());
        final List<ViewProfileOutputData.ReviewSummary> reviews = new ArrayList<>();
        for (Review review : user.getReviews()) {
            reviews.add(new ViewProfileOutputData.ReviewSummary(review.getStarRating(), text(review.getDescription())));
        }
        presenter.prepareSuccessView(new ViewProfileOutputData(user.getUsername(), displayName(user),
                text(user.getProfileImage()), text(user.getBio()), text(user.getCampus()),
                user.getUserRating(), own, activeListings(user), reviews));
    }

    /**
     * Joins the first and last name into the name shown on the profile.
     *
     * @param user the account
     * @return the display name
     */
    public static String displayName(User user) {
        return (text(user.getFirstName()) + " " + text(user.getLastName())).trim();
    }

    private static List<ViewProfileOutputData.ListingSummary> activeListings(User user) {
        final List<ViewProfileOutputData.ListingSummary> result = new ArrayList<>();
        for (Listing listing : user.getListings()) {
            if (listing.getStatus() == Listing.Status.Active) {
                result.add(new ViewProfileOutputData.ListingSummary(listing.getId(), listing.getName(),
                        listing.getPrice()));
            }
        }
        return result;
    }

    private static String text(String value) {
        if (value == null) {
            return "";
        }
        return value;
    }
}
