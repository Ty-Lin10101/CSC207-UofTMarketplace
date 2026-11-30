package use_case.login;

import entity.User;
import use_case.DataAccessException;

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
        if (inputData.getEmail() == null || inputData.getEmail().isBlank()) {
            loginPresenter.prepareFailView("Please enter your email.");
            return;
        }

        if (inputData.getPassword() == null || inputData.getPassword().isEmpty()) {
            loginPresenter.prepareFailView("Please enter a password.");
            return;
        }

        String email = inputData.getEmail().trim().toLowerCase();
        String password = inputData.getPassword();

        final User user;
        try {
            user = userDataAccess.logIn(email, password);
        }
        catch (DataAccessException exception) {
            loginPresenter.prepareFailView(DataAccessException.USER_MESSAGE);
            return;
        }

        // Same message either way, so the form doesn't reveal which emails have accounts.
        if (user == null) {
            loginPresenter.prepareFailView("Incorrect email or password.");
            return;
        }

        LoginOutputData outputData = new LoginOutputData(user.getUsername(), user.getEmail(),
                displayName(user));
        loginPresenter.prepareSuccessView(outputData);
    }

    private static String displayName(User user) {
        if (user.getFirstName() == null || user.getFirstName().isBlank()) {
            return user.getUsername();
        }
        return user.getFirstName();
    }
}
