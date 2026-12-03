package use_case.view_profile;

/**
 * Output boundary for Use Case 3, View Profile.
 *
 * @author Tony Lin
 */
public interface ViewProfileOutputBoundary {
    /**
     * Presents the profile.
     *
     * @param outputData the public profile
     */
    void prepareSuccessView(ViewProfileOutputData outputData);

    /**
     * Presents an error, such as "This user is no longer available".
     *
     * @param errorMessage the message to show
     */
    void prepareFailView(String errorMessage);
}
