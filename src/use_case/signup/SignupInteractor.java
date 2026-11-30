package use_case.signup;

import entity.User;
import use_case.DataAccessException;

public class SignupInteractor implements SignupInputBoundary {
    private static final String PASSWORD_SYMBOLS = ".!@#$%^&*()-=";
    private static final int MIN_PASSWORD_LENGTH = 8;
    private final SignupUserDataAccessInterface userDataAccess;
    private final SignupOutputBoundary signupPresenter;

    public SignupInteractor(SignupUserDataAccessInterface userDataAccess,
                            SignupOutputBoundary signupPresenter) {
        this.userDataAccess = userDataAccess;
        this.signupPresenter = signupPresenter;
    }

    @Override
    public void execute(SignupInputData inputData) {
        if (isBlank(inputData.getFirstName()) || isBlank(inputData.getLastName())
                || isBlank(inputData.getUsername()) || isBlank(inputData.getEmail())
                || isBlank(inputData.getCampus())) {
            signupPresenter.prepareFailView("All fields are required.");
            return;
        }

        String email = inputData.getEmail().trim().toLowerCase();
        // Usernames are stored in lowercase so "Tyler" and "tyler" can't both exist.
        String username = inputData.getUsername().trim().toLowerCase();
        String password = inputData.getPassword();

        if (!isUofTEmail(email)) {
            signupPresenter.prepareFailView("Please enter a valid UofT email (@mail.utoronto.ca or @utoronto.ca).");
            return;
        }

        if (!isValidUsername(username)) {
            signupPresenter.prepareFailView("Username must contain only alphanumeric characters or underscores.");
            return;
        }

        if (username.matches("^_+$")) {
            signupPresenter.prepareFailView("Username cannot contain only underscores.");
            return;
        }

        try {
            if (userDataAccess.existsByUsername(username)) {
                signupPresenter.prepareFailView("Username is already taken.");
                return;
            }

            if (userDataAccess.existsByEmail(email)) {
                signupPresenter.prepareFailView("An account with this UofT email already exists.");
                return;
            }
        }
        catch (DataAccessException exception) {
            signupPresenter.prepareFailView(DataAccessException.USER_MESSAGE);
            return;
        }

        if (isBlank(password)) {
            signupPresenter.prepareFailView("Please set a password.");
            return;
        }

        if (!password.equals(inputData.getRepeatPassword())) {
            signupPresenter.prepareFailView("Passwords do not match.");
            return;
        }

        if (!isStrongPassword(password)) {
            signupPresenter.prepareFailView("Password must be at least 8 characters and include uppercase "
                    + "and lowercase letters, a number, and a symbol (" + PASSWORD_SYMBOLS + ").");
            return;
        }

        // The password goes straight to storage, which hashes it; the entity never holds it.
        User newUser = new User(
                inputData.getFirstName().trim(),
                inputData.getLastName().trim(),
                username,
                email,
                null,
                "",
                "",
                inputData.getCampus().trim()
        );
        try {
            userDataAccess.createAccount(newUser, password);
        }
        catch (IllegalArgumentException exception) {
            signupPresenter.prepareFailView(exception.getMessage());
            return;
        }
        catch (DataAccessException exception) {
            signupPresenter.prepareFailView(DataAccessException.USER_MESSAGE);
            return;
        }

        SignupOutputData outputData = new SignupOutputData(newUser.getUsername(), newUser.getEmail(),
                newUser.getFirstName());
        signupPresenter.prepareSuccessView(outputData);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isUofTEmail(String email) {
        return email.endsWith("@mail.utoronto.ca") || email.endsWith("@utoronto.ca");
    }

    private boolean isValidUsername(String username) {
        return username != null && username.matches("^[a-zA-Z0-9_]+$");
    }

    private boolean isStrongPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            return false;
        }
        boolean hasUpperCaseLetter = false;
        boolean hasLowerCaseLetter = false;
        boolean hasSymbol = false;
        boolean hasDigit = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpperCaseLetter = true;
            }
            else if (Character.isLowerCase(c)) {
                hasLowerCaseLetter = true;
            }
            else if (Character.isDigit(c)) {
                hasDigit = true;
            }
            else if (PASSWORD_SYMBOLS.indexOf(c) != -1) {
                hasSymbol = true;
            }
        }
        return hasUpperCaseLetter && hasLowerCaseLetter && hasSymbol && hasDigit;
    }
}