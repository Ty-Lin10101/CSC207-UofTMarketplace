package interface_adapter.view_profile;

import use_case.view_profile.ViewProfileOutputData.ReviewSummary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the profile screen shows. Shared by View Profile and Edit Profile, since both use
 * the same screen.
 *
 * @author Tony Lin
 */
public class ProfileState {
    private String username = "";
    private String displayName = "";
    private String profileImage = "";
    private String bio = "";
    private String campus = "";
    private String rating = "";
    private List<ReviewSummary> reviews = List.of();
    private List<ListingRow> listings = new ArrayList<>();
    private boolean ownProfile;
    private boolean editing;
    private String message = "";

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getProfileImage() {
        return profileImage;
    }

    public void setProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getCampus() {
        return campus;
    }

    public void setCampus(String campus) {
        this.campus = campus;
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public List<ListingRow> getListings() {
        return Collections.unmodifiableList(listings);
    }

    public void setListings(List<ListingRow> listings) {
        this.listings = new ArrayList<>(listings);
    }

    public List<ReviewSummary> getReviews() {
        return reviews;
    }

    public void setReviews(List<ReviewSummary> reviews) {
        this.reviews = List.copyOf(reviews);
    }

    public boolean isOwnProfile() {
        return ownProfile;
    }

    public void setOwnProfile(boolean ownProfile) {
        this.ownProfile = ownProfile;
    }

    public boolean isEditing() {
        return editing;
    }

    public void setEditing(boolean editing) {
        this.editing = editing;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    /** One active listing on the profile, with the id needed to open it. */
    public static final class ListingRow {
        private final int id;
        private final String title;
        private final String price;

        public ListingRow(int id, String title, String price) {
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

        /**
         * Returns the price ready to show, such as "$12.50".
         *
         * @return the formatted price
         */
        public String getPrice() {
            return price;
        }
    }
}
