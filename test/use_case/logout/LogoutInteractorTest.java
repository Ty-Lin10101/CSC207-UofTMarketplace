package use_case.logout;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the Log Out use case.
 */
final class LogoutInteractorTest {
    private FakeSession session;
    private RecordingPresenter presenter;
    private LogoutInteractor interactor;

    @BeforeEach
    void setUp() {
        session = new FakeSession();
        presenter = new RecordingPresenter();
        interactor = new LogoutInteractor(session, presenter);
    }

    @Test
    void logsOutTheSignedInUser() {
        session.current = "demo";
        interactor.execute(new LogoutInputData(null));

        assertTrue(session.loggedOut);
        assertNull(session.current);
        assertEquals("demo", presenter.output.getUsername());
        assertNull(presenter.error);
    }

    @Test
    void signedInUserWinsOverTheUsernamePassedIn() {
        session.current = "demo";
        interactor.execute(new LogoutInputData("someone_else"));
        assertEquals("demo", presenter.output.getUsername());
    }

    @Test
    void usesThePassedUsernameWhenNobodyIsSignedIn() {
        interactor.execute(new LogoutInputData("demo"));
        assertEquals("demo", presenter.output.getUsername());
        assertTrue(session.loggedOut);
    }

    @Test
    void nullRequestStillLogsOut() {
        interactor.execute(null);
        assertTrue(session.loggedOut);
        assertNull(presenter.output.getUsername());
    }

    @Test
    void supabaseFailureShowsAnError() {
        session.current = "demo";
        session.fails = true;
        interactor.execute(new LogoutInputData(null));

        assertEquals("Unable to contact Supabase while logging out. Please try again.", presenter.error);
        assertNull(presenter.output);
    }

    @Test
    void defaultLogoutClearsTheCurrentUser() throws IOException {
        SimpleSession simple = new SimpleSession();
        simple.current = "demo";
        simple.logout();
        assertNull(simple.current);
    }

    /** Stands in for the Supabase logout DAO. */
    private static final class FakeSession implements LogoutUserDataAccessInterface {
        private String current;
        private boolean fails;
        private boolean loggedOut;

        @Override
        public String getCurrentUsername() {
            return current;
        }

        @Override
        public void setCurrentUsername(String username) {
            current = username;
        }

        @Override
        public void logout() throws IOException {
            if (fails) {
                throw new IOException("offline");
            }
            loggedOut = true;
            current = null;
        }
    }

    /** Uses the interface's default logout. */
    private static final class SimpleSession implements LogoutUserDataAccessInterface {
        private String current;

        @Override
        public String getCurrentUsername() {
            return current;
        }

        @Override
        public void setCurrentUsername(String username) {
            current = username;
        }
    }

    /** Remembers what the interactor presented. */
    private static final class RecordingPresenter implements LogoutOutputBoundary {
        private LogoutOutputData output;
        private String error;

        @Override
        public void prepareSuccessView(LogoutOutputData outputData) {
            output = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }
}
