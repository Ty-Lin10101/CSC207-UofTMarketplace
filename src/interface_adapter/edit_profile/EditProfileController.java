package interface_adapter.edit_profile;

import use_case.edit_profile.EditProfileInputBoundary;
import use_case.edit_profile.EditProfileInputData;

/**
 * Controller for Use Case 4, Edit Profile.
 *
 * @author Tony Lin
 */
public class EditProfileController {
    private final EditProfileInputBoundary interactor;

    public EditProfileController(EditProfileInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Opens the edit form.
     *
     * @param username the profile to edit
     */
    public void startEditing(String username) {
        interactor.startEditing(username);
    }

    /**
     * Saves the form.
     *
     * @param username the profile being edited
     * @param displayName the display name
     * @param profileImage the picture's file path, or empty for none
     * @param bio the bio
     * @param campus the campus
     */
    public void execute(String username, String displayName, String profileImage, String bio, String campus) {
        interactor.execute(new EditProfileInputData(username, displayName, profileImage, bio, campus));
    }

    /**
     * Closes the form without saving.
     *
     * @param username the profile being edited
     */
    public void cancel(String username) {
        interactor.cancel(username);
    }
}
