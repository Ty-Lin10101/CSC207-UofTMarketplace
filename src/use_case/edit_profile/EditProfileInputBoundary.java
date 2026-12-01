package use_case.edit_profile;

/**
 * Input boundary for Use Case 4, Edit Profile.
 *
 * @author Tony Lin
 */
public interface EditProfileInputBoundary {
    /**
     * Steps 1-2: the user chooses "Edit" and the system provides the current information.
     *
     * @param username the profile to edit
     */
    void startEditing(String username);

    /**
     * Steps 3-5: saves the updated information and presents the updated profile.
     *
     * @param inputData the updated display name, picture, bio and campus
     */
    void execute(EditProfileInputData inputData);

    /**
     * Extension 3a: the user cancels and the profile stays unchanged.
     *
     * @param username the profile being edited
     */
    void cancel(String username);
}
