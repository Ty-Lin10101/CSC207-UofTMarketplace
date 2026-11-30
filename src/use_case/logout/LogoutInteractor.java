package use_case.logout;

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
        dataAccess.setCurrentUsername(null);
        presenter.prepareSuccessView(username);
    }
}
