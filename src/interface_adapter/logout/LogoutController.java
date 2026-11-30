package interface_adapter.logout;

import use_case.logout.LogoutInputBoundary;

/**
 * Turns the Log out button into a use case call.
 *
 * @author Tony Lin
 */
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
