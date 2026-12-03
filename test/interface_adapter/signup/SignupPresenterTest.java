package interface_adapter.signup;

import interface_adapter.login.LoginViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.signup.SignupOutputData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link SignupPresenter}.
 */
final class SignupPresenterTest {
    private SignupViewModel signupViewModel;
    private LoginViewModel loginViewModel;
    private int signupEvents;
    private int loginEvents;
    private SignupPresenter presenter;

    @BeforeEach
    void setUp() {
        signupViewModel = new SignupViewModel();
        loginViewModel = new LoginViewModel();
        signupViewModel.addPropertyChangeListener(event -> signupEvents++);
        loginViewModel.addPropertyChangeListener(event -> loginEvents++);
        presenter = new SignupPresenter(signupViewModel, loginViewModel);
    }

    @Test
    void successClearsTheErrorAndFillsTheLoginEmail() {
        signupViewModel.getState().setErrorMessage("old error");
        presenter.prepareSuccessView(new SignupOutputData("tony", "tony@utoronto.ca"));

        assertNull(signupViewModel.getState().getErrorMessage());
        assertEquals("tony@utoronto.ca", loginViewModel.getState().getEmail());
        assertEquals(1, signupEvents);
        assertEquals(1, loginEvents);
    }

    @Test
    void failureShowsTheErrorOnTheSignupScreenOnly() {
        presenter.prepareFailView("Username is already taken.");

        assertEquals("Username is already taken.", signupViewModel.getState().getErrorMessage());
        assertEquals(1, signupEvents);
        assertEquals(0, loginEvents);
    }
}
