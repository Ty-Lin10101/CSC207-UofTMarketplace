package use_case.logout;

import java.io.IOException;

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

        try {
            userDataAccess.logout();
        }
        catch (IOException exception) {
            logoutPresenter.prepareFailView("Unable to contact Supabase while logging out. Please try again.");
            return;
        }

        LogoutOutputData outputData = new LogoutOutputData(username);
        logoutPresenter.prepareSuccessView(outputData);
    }
}