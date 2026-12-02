package use_case.logout;

public class LogoutInteractor implements LogoutInputBoundary {
    private final LogoutUserDataAccessInterface userDataAccess;
    private final LogoutOutputBoundary logoutPresenter;

    public LogoutInteractor(LogoutUserDataAccessInterface userDataAccess,
                            LogoutOutputBoundary logoutPresenter) {
        this.userDataAccess = userDataAccess;
        this.logoutPresenter = logoutPresenter;
    }

    @Override
    public void execute(LogoutInputData inputData) {
        String username = userDataAccess.getCurrentUsername();
        if (username == null && inputData != null) {
            username = inputData.getUsername();
        }

        // Clear the active session in the DAO
        userDataAccess.setCurrentUsername(null);

        LogoutOutputData outputData = new LogoutOutputData(username);
        logoutPresenter.prepareSuccessView(outputData);
    }
}