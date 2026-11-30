package interface_adapter.logout;

import use_case.logout.LogoutInputBoundary;

public class LogoutController {
    private final LogoutInputBoundary interactor;

    public LogoutController(LogoutInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Signs the current user out. */
    public void execute() {
        interactor.execute();
    }
}
