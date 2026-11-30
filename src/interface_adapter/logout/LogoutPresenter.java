package interface_adapter.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewNames;
import interface_adapter.session.SessionViewModel;
import use_case.logout.LogoutOutputBoundary;

/**
 * Returns to the log-in screen after signing out.
 *
 * @author Tony Lin
 */
public class LogoutPresenter implements LogoutOutputBoundary {
    private final SessionViewModel sessionViewModel;
    private final ViewManagerModel viewManagerModel;

    public LogoutPresenter(SessionViewModel sessionViewModel, ViewManagerModel viewManagerModel) {
        this.sessionViewModel = sessionViewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(String username) {
        sessionViewModel.signOut();
        viewManagerModel.setActiveView(ViewNames.LOGIN);
    }
}
