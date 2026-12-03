package interface_adapter.logout;

import org.junit.jupiter.api.Test;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInputData;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link LogoutController}.
 */
final class LogoutControllerTest {
    @Test
    void passesTheUsernameToTheInteractor() {
        List<LogoutInputData> received = new ArrayList<>();
        LogoutInputBoundary interactor = received::add;

        new LogoutController(interactor).execute("demo");

        assertEquals("demo", received.get(0).getUsername());
    }

    @Test
    void noArgumentLogsOutWhoeverIsSignedIn() {
        List<LogoutInputData> received = new ArrayList<>();
        LogoutInputBoundary interactor = received::add;

        new LogoutController(interactor).execute();

        assertEquals(1, received.size());
        assertNull(received.get(0).getUsername());
    }
}
