package use_case.edit_profile;

/**
 * Output boundary for Use Case 4, Edit Profile.
 *
 * @author Tony Lin
 */
public interface EditProfileOutputBoundary {
    /**
     * Opens the edit form filled with the current information.
     *
     * @param outputData the current profile
     */
    void prepareEditView(EditProfileOutputData outputData);

    /**
     * Presents the updated profile.
     *
     * @param outputData the saved profile
     */
    void prepareSuccessView(EditProfileOutputData outputData);

    /**
     * Leaves edit mode and shows the unchanged profile.
     *
     * @param outputData the stored profile
     */
    void prepareCancelView(EditProfileOutputData outputData);

    /**
     * Shows an error and keeps the user's draft in the form.
     *
     * @param errorMessage the message to show
     */
    void prepareFailView(String errorMessage);
}
