package interface_adapter.login;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.login.LoginOutputData;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link LoginPresenter}.
 */
final class LoginPresenterTest {
    private LoginViewModel viewModel;
    private int events;
    private LoginPresenter presenter;

    @BeforeEach
    void setUp() {
        viewModel = new LoginViewModel();
        viewModel.getState().setPassword("typed password");
        viewModel.addPropertyChangeListener(event -> events++);
        presenter = new LoginPresenter(viewModel);
    }

    @Test
    void successClearsTheErrorAndPassword() {
        viewModel.getState().setErrorMessage("old error");
        presenter.prepareSuccessView(new LoginOutputData("demo", "demo@utoronto.ca"));

        assertNull(viewModel.getState().getErrorMessage());
        assertEquals("", viewModel.getState().getPassword());
        assertEquals(1, events);
    }

    @Test
    void failureShowsTheErrorAndClearsThePassword() {
        presenter.prepareFailView("Incorrect email or password.");

        assertEquals("Incorrect email or password.", viewModel.getState().getErrorMessage());
        assertEquals("", viewModel.getState().getPassword());
        assertEquals(1, events);
    }
}
