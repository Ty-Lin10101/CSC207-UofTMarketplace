package interface_adapter.view_profile;

import use_case.view_profile.ViewProfileInputBoundary;
import use_case.view_profile.ViewProfileInputData;

/**
 * Controller for Use Case 3, View Profile.
 *
 * @author Tony Lin
 */
public class ViewProfileController {
    private final ViewProfileInputBoundary interactor;

    public ViewProfileController(ViewProfileInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Opens someone's profile, for example a listing's seller.
     *
     * @param username whose profile to show
     */
    public void execute(String username) {
        interactor.execute(new ViewProfileInputData(username));
    }

    /** Opens the signed-in user's own profile. */
    public void viewOwnProfile() {
        interactor.viewOwnProfile();
    }
}
