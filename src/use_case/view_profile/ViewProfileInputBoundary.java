package use_case.view_profile;

/**
 * Input boundary for Use Case 3, View Profile.
 *
 * @author Tony Lin
 */
public interface ViewProfileInputBoundary {
    /**
     * Shows the profile the user chose, for example by clicking a seller's name.
     *
     * @param inputData whose profile to show
     */
    void execute(ViewProfileInputData inputData);

    /** Shows the signed-in user's own profile ("My profile"). */
    void viewOwnProfile();
}
