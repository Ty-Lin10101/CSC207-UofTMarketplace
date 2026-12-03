package use_case.edit_profile;

import Entities.User;
import Entities.UserProfile;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Use Case 4, Edit Profile: lets the signed-in user change their display name, picture,
 * bio and campus. Invalid input shows an error and keeps the form open; cancelling
 * leaves the profile unchanged.
 *
 * @author Tony Lin
 */
public class EditProfileInteractor implements EditProfileInputBoundary {
    /** The UofT campuses a profile can list. */
    public static final List<String> CAMPUSES = Collections.unmodifiableList(
            Arrays.asList("St. George", "Scarborough", "Mississauga"));
    static final int MAX_NAME = 80;
    static final int MAX_BIO = 1000;
    static final int MAX_PICTURE = 2048;
    private static final String USER_UNAVAILABLE = "This user is no longer available";

    private final EditProfileDataAccessInterface dataAccess;
    private final EditProfileOutputBoundary presenter;

    public EditProfileInteractor(EditProfileDataAccessInterface dataAccess, EditProfileOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void startEditing(String username) {
        final User user = ownAccount(username);
        if (user != null) {
            presenter.prepareEditView(toOutput(user));
        }
    }

    @Override
    public void cancel(String username) {
        // The draft only lives in the view, so cancelling writes nothing.
        final User user = ownAccount(username);
        if (user != null) {
            presenter.prepareCancelView(toOutput(user));
        }
    }

    @Override
    public void execute(EditProfileInputData inputData) {
        if (inputData == null) {
            presenter.prepareFailView("Provide profile details.");
            return;
        }
        if (ownAccount(inputData.getUsername()) == null) {
            return;
        }
        final String name = trim(inputData.getDisplayName());
        final String picture = trim(inputData.getProfileImage());
        final String bio = trim(inputData.getBio());
        final String campus = trim(inputData.getCampus());
        final String error = validate(name, picture, bio, campus);
        if (error != null) {
            presenter.prepareFailView(error);
            return;
        }
        final String[] names = name.split("\\s+", 2);
        String lastName = "";
        if (names.length == 2) {
            lastName = names[1];
        }
        final UserProfile updated = new UserProfile(names[0], lastName, picture, bio, campus);
        try {
            if (!dataAccess.updateProfile(inputData.getUsername(), updated)) {
                presenter.prepareFailView(USER_UNAVAILABLE);
                return;
            }
        }
        catch (IOException exception) {
            presenter.prepareFailView("Unable to save profile. Your changes are still in the form; please retry.");
            return;
        }
        presenter.prepareSuccessView(new EditProfileOutputData(inputData.getUsername(),
                (names[0] + " " + lastName).trim(), picture, bio, campus));
    }

    private static String validate(String name, String picture, String bio, String campus) {
        String error = null;
        if (name.isEmpty()) {
            error = "Display name can't be empty.";
        }
        else if (name.length() > MAX_NAME) {
            error = "Display name must be at most " + MAX_NAME + " characters.";
        }
        else if (bio.length() > MAX_BIO) {
            error = "Bio must be at most " + MAX_BIO + " characters.";
        }
        else if (picture.length() > MAX_PICTURE) {
            error = "Profile picture path is too long.";
        }
        else if (!CAMPUSES.contains(campus)) {
            error = "Choose a UofT campus.";
        }
        return error;
    }

    /**
     * Checks that the signed-in user is editing their own, existing account.
     *
     * @param username the profile being edited
     * @return the account, or null after presenting why it can't be edited
     */
    private User ownAccount(String username) {
        final String current = dataAccess.getCurrentUsername();
        User user = null;
        if (current == null || current.isBlank()) {
            presenter.prepareFailView("Log in to edit your profile.");
        }
        else if (!current.equals(username)) {
            presenter.prepareFailView("You can only edit your own profile.");
        }
        else {
            try {
                user = dataAccess.getUser(username);
                if (user == null) {
                    presenter.prepareFailView(USER_UNAVAILABLE);
                }
            }
            catch (IOException exception) {
                presenter.prepareFailView("Unable to load profile. Please try again.");
            }
        }
        return user;
    }

    private static EditProfileOutputData toOutput(User user) {
        final String name = (trim(user.getFirstName()) + " " + trim(user.getLastName())).trim();
        return new EditProfileOutputData(user.getUsername(), name, trim(user.getProfileImage()),
                trim(user.getBio()), trim(user.getCampus()));
    }

    private static String trim(String value) {
        if (value == null) {
            return "";
        }
        return value.trim();
    }
}
