package use_case.login;

import Entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for UC2, Log In.
 */
final class LoginInteractorTest {
    private FakeAccounts accounts;
    private RecordingPresenter presenter;
    private LoginInteractor interactor;

    @BeforeEach
    void setUp() {
        accounts = new FakeAccounts();
        presenter = new RecordingPresenter();
        interactor = new LoginInteractor(accounts, presenter);
    }

    @Test
    void correctCredentialsLogInAndSetTheCurrentUser() {
        interactor.execute(new LoginInputData(" Demo@UToronto.ca ", "CampusDemo1!"));

        assertNull(presenter.error);
        assertEquals("demo", presenter.output.getUsername());
        assertEquals("demo@utoronto.ca", presenter.output.getEmail());
        assertEquals("demo", accounts.current);
        assertEquals("demo@utoronto.ca", accounts.lastEmail);
    }

    @Test
    void missingEmailIsRejected() {
        for (String email : new String[] {null, "", "   "}) {
            interactor.execute(new LoginInputData(email, "CampusDemo1!"));
            assertEquals("Please enter an email", presenter.error);
        }
        assertEquals(0, accounts.attempts);
    }

    @Test
    void missingPasswordIsRejected() {
        for (String password : new String[] {null, ""}) {
            interactor.execute(new LoginInputData("demo@utoronto.ca", password));
            assertEquals("Please enter a password.", presenter.error);
        }
        assertEquals(0, accounts.attempts);
    }

    @Test
    void wrongPasswordIsRejected() {
        interactor.execute(new LoginInputData("demo@utoronto.ca", "wrong"));
        assertEquals("Incorrect email or password. Please check your credentials and try again.", presenter.error);
        assertNull(accounts.current);
        assertNull(presenter.output);
    }

    @Test
    void connectionFailureAsksToRetry() {
        accounts.offline = true;
        interactor.execute(new LoginInputData("demo@utoronto.ca", "CampusDemo1!"));
        assertEquals("Unable to log in. Please check your connection and try again.", presenter.error);
        assertNull(accounts.current);
    }

    /** Knows one account: demo@utoronto.ca / CampusDemo1!. */
    private static final class FakeAccounts implements LoginUserDataAccessInterface {
        private boolean offline;
        private int attempts;
        private String lastEmail;
        private String current;

        @Override
        public User authenticate(String email, String password) throws IOException {
            attempts++;
            lastEmail = email;
            if (offline) {
                throw new IOException("offline");
            }
            if ("demo@utoronto.ca".equals(email) && "CampusDemo1!".equals(password)) {
                return new User("Demo", "Seller", "demo", email, null, "", "", "St. George");
            }
            return null;
        }

        @Override
        public void setCurrentUsername(String username) {
            current = username;
        }
    }

    /** Remembers what the interactor presented. */
    private static final class RecordingPresenter implements LoginOutputBoundary {
        private LoginOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(LoginOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
