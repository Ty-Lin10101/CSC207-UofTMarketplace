package use_case.login;

import Entities.User;

import java.io.IOException;

public class LoginInteractor implements LoginInputBoundary {
    private final LoginUserDataAccessInterface userDataAccess;
    private final LoginOutputBoundary loginPresenter;

    public LoginInteractor(LoginUserDataAccessInterface userDataAccess,
                           LoginOutputBoundary loginPresenter) {
        this.userDataAccess = userDataAccess;
        this.loginPresenter = loginPresenter;
    }

    @Override
    public void execute(LoginInputData inputData) {
        if ( inputData.getEmail() == null || inputData.getEmail().trim().isEmpty() ) {
            loginPresenter.prepareFailView("Please enter an email");
            return;
        }

        if ( inputData.getPassword() == null || inputData.getPassword().isEmpty()) {
            loginPresenter.prepareFailView("Please enter a password.");
            return;
        }

        String email = inputData.getEmail().trim().toLowerCase();
        String password = inputData.getPassword();

        final User user;
        try {
            user = userDataAccess.authenticate(email, password);
        }
        catch (IOException exception) {
            loginPresenter.prepareFailView("Unable to log in. Please check your connection and try again.");
            return;
        }
        if (user == null) {
            loginPresenter.prepareFailView("Incorrect email or password. Please check your credentials and try again.");
            return;
        }

        userDataAccess.setCurrentUsername(user.getUsername());
        LoginOutputData outputData = new LoginOutputData(user.getUsername(), user.getEmail());
        loginPresenter.prepareSuccessView(outputData);
    }
}