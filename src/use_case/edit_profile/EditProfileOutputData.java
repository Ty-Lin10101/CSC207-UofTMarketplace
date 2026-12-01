package use_case.edit_profile;

/**
 * The editable part of a profile, as stored.
 *
 * @author Tony Lin
 */
public class EditProfileOutputData {
    private final String username;
    private final String displayName;
    private final String profileImage;
    private final String bio;
    private final String campus;

    public EditProfileOutputData(String username, String displayName, String profileImage, String bio,
                                 String campus) {
        this.username = username;
        this.displayName = displayName;
        this.profileImage = profileImage;
        this.bio = bio;
        this.campus = campus;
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
}
