package use_case.view_profile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The public part of a profile: display name, picture, bio, campus, rating and active
 * listings. It never contains the email, password or bookmarks.
 *
 * @author Tony Lin
 */
public class ViewProfileOutputData {
    private final String username;
    private final String displayName;
    private final String profileImage;
    private final String bio;
    private final String campus;
    private final double rating;
    private final boolean ownProfile;
    private final List<ListingSummary> activeListings;
    private final List<ReviewSummary> reviews;

    public ViewProfileOutputData(String username, String displayName, String profileImage, String bio,
                                 String campus, double rating, boolean ownProfile,
                                 List<ListingSummary> activeListings) {
        this(username, displayName, profileImage, bio, campus, rating, ownProfile, activeListings, List.of());
    }

    public ViewProfileOutputData(String username, String displayName, String profileImage, String bio,
                                 String campus, double rating, boolean ownProfile,
                                 List<ListingSummary> activeListings, List<ReviewSummary> reviews) {
        this.username = username;
        this.displayName = displayName;
        this.profileImage = profileImage;
        this.bio = bio;
        this.campus = campus;
        this.rating = rating;
        this.ownProfile = ownProfile;
        this.activeListings = Collections.unmodifiableList(new ArrayList<>(activeListings));
        this.reviews = List.copyOf(reviews);
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getProfileImage() {
        return profileImage;
    }

    public String getBio() {
        return bio;
    }

    public String getCampus() {
        return campus;
    }

    public double getRating() {
        return rating;
    }

    /**
     * Whether the viewer is looking at their own profile, so it can be edited.
     *
     * @return true for the signed-in user's own profile
     */
    public boolean isOwnProfile() {
        return ownProfile;
    }

    public List<ListingSummary> getActiveListings() {
        return activeListings;
    }

    public List<ReviewSummary> getReviews() {
        return reviews;
    }

    public static final class ReviewSummary {
        private final float stars;
        private final String description;

        public ReviewSummary(float stars, String description) {
            this.stars = stars;
            this.description = description;
        }

        public float getStars() {
            return stars;
        }

        public String getDescription() {
            return description;
        }
    }

    /** One active listing shown on a profile. */
    public static class ListingSummary {
        private final int id;
        private final String title;
        private final double price;

        public ListingSummary(int id, String title, double price) {
            this.id = id;
            this.title = title;
            this.price = price;
        }

        public int getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public double getPrice() {
            return price;
        }
    }
}
