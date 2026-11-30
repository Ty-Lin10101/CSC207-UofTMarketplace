package interface_adapter.login;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.session.SessionViewModel;
import use_case.login.LoginOutputBoundary;
import use_case.login.LoginOutputData;

public class LoginPresenter implements LoginOutputBoundary {
    private final LoginViewModel loginViewModel;
    private final SessionViewModel sessionViewModel;
    private final ViewManagerModel viewManagerModel;

    public LoginPresenter(LoginViewModel loginViewModel, SessionViewModel sessionViewModel,
                          ViewManagerModel viewManagerModel) {
        this.loginViewModel = loginViewModel;
        this.sessionViewModel = sessionViewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(LoginOutputData outputData) {
        final LoginState state = loginViewModel.getState();
        state.setErrorMessage(null);
        state.setPassword("");
        loginViewModel.firePropertyChanged();
        sessionViewModel.signIn(outputData.getUsername(), outputData.getDisplayName());
        viewManagerModel.setActiveView(ViewNames.BROWSE);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        final LoginState state = loginViewModel.getState();
        state.setErrorMessage(errorMessage);
        state.setPassword("");
        loginViewModel.firePropertyChanged();
    }
}
