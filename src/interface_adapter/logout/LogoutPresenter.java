package interface_adapter.logout;

import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import use_case.logout.LogoutOutputBoundary;
import use_case.logout.LogoutOutputData;

public class LogoutPresenter implements LogoutOutputBoundary {
    private final LoginViewModel loginViewModel;

    public LogoutPresenter(LoginViewModel loginViewModel) {
        this.loginViewModel = loginViewModel;
    }

    @Override
    public void prepareSuccessView(LogoutOutputData outputData) {
        LoginState loginState = loginViewModel.getState();
        loginState.setEmail("");
        loginState.setPassword("");
        loginState.setErrorMessage(null);
        loginViewModel.firePropertyChanged();
    }

    @Override
    public void prepareFailView(String errorMessage) {
        loginViewModel.getState().setErrorMessage(errorMessage);
        loginViewModel.firePropertyChanged();
    }
}