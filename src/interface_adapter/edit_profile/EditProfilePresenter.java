package interface_adapter.edit_profile;

import interface_adapter.view_profile.ProfileState;
import interface_adapter.view_profile.ProfileViewModel;
import use_case.edit_profile.EditProfileOutputBoundary;
import use_case.edit_profile.EditProfileOutputData;

/**
 * Presenter for Use Case 4, Edit Profile. It updates the same view model as View Profile,
 * because editing happens on the profile screen.
 *
 * @author Tony Lin
 */
public class EditProfilePresenter implements EditProfileOutputBoundary {
    private final ProfileViewModel viewModel;

    public EditProfilePresenter(ProfileViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareEditView(EditProfileOutputData outputData) {
        show(outputData, true, "");
    }

    @Override
    public void prepareSuccessView(EditProfileOutputData outputData) {
        show(outputData, false, "Profile saved.");
    }

    @Override
    public void prepareCancelView(EditProfileOutputData outputData) {
        show(outputData, false, "");
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.getState().setMessage(errorMessage);
        viewModel.fireError();
    }

    private void show(EditProfileOutputData outputData, boolean editing, String message) {
        final ProfileState state = viewModel.getState();
        state.setUsername(outputData.getUsername());
        state.setDisplayName(outputData.getDisplayName());
        state.setProfileImage(outputData.getProfileImage());
        state.setBio(outputData.getBio());
        state.setCampus(outputData.getCampus());
        state.setOwnProfile(true);
        state.setEditing(editing);
        state.setMessage(message);
        viewModel.firePropertyChanged();
    }
}
