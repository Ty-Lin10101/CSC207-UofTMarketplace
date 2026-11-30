package use_case.logout;

import use_case.DataAccessException;

/**
 * Signs the current user out, even if remote storage can't be reached.
 *
 * @author Tony Lin
 */
public class LogoutInteractor implements LogoutInputBoundary {
    private final LogoutDataAccessInterface dataAccess;
    private final LogoutOutputBoundary presenter;

    public LogoutInteractor(LogoutDataAccessInterface dataAccess, LogoutOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute() {
        final String username = dataAccess.getCurrentUsername();
        try {
            dataAccess.setCurrentUsername(null);
        }
        catch (DataAccessException exception) {
            // The remote session will expire on its own; the user is still signed out here.
        }
        presenter.prepareSuccessView(username);
    }
}
