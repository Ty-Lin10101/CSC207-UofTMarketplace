package interface_adapter.logout;

import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.logout.LogoutOutputData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link LogoutPresenter}.
 */
final class LogoutPresenterTest {
    private LoginViewModel loginViewModel;
    private int events;
    private LogoutPresenter presenter;

    @BeforeEach
    void setUp() {
        loginViewModel = new LoginViewModel();
        LoginState state = loginViewModel.getState();
        state.setEmail("demo@utoronto.ca");
        state.setPassword("CampusDemo1!");
        state.setErrorMessage("old error");
        loginViewModel.addPropertyChangeListener(event -> events++);
        presenter = new LogoutPresenter(loginViewModel);
    }

    @Test
    void successResetsTheLoginScreen() {
        presenter.prepareSuccessView(new LogoutOutputData("demo"));

        LoginState state = loginViewModel.getState();
        assertEquals("", state.getEmail());
        assertEquals("", state.getPassword());
        assertNull(state.getErrorMessage());
        assertEquals(1, events);
    }

    @Test
    void failureShowsTheErrorOnTheLoginScreen() {
        presenter.prepareFailView("Unable to contact Supabase while logging out. Please try again.");

        assertEquals("Unable to contact Supabase while logging out. Please try again.",
                loginViewModel.getState().getErrorMessage());
        assertEquals(1, events);
    }
}
