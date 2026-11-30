package interface_adapter.signup;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.session.SessionViewModel;
import use_case.signup.SignupOutputBoundary;
import use_case.signup.SignupOutputData;

/** A successful sign-up also signs the new user in and opens the marketplace. */
public class SignupPresenter implements SignupOutputBoundary {
    private final SignupViewModel signupViewModel;
    private final SessionViewModel sessionViewModel;
    private final ViewManagerModel viewManagerModel;

    public SignupPresenter(SignupViewModel signupViewModel, SessionViewModel sessionViewModel,
                           ViewManagerModel viewManagerModel) {
        this.signupViewModel = signupViewModel;
        this.sessionViewModel = sessionViewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(SignupOutputData outputData) {
        signupViewModel.setState(new SignupState());
        signupViewModel.firePropertyChanged();
        sessionViewModel.signIn(outputData.getUsername(), outputData.getDisplayName());
        viewManagerModel.setActiveView(ViewNames.BROWSE);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final SignupState state = signupViewModel.getState();
        state.setErrorMessage(errorMessage);
        signupViewModel.firePropertyChanged();
    }
}
