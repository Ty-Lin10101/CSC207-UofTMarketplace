package interface_adapter.login;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link LoginState}.
 */
final class LoginStateTest {
    @Test
    void startsEmptyWithNoError() {
        LoginState state = new LoginState();
        assertEquals("", state.getEmail());
        assertEquals("", state.getPassword());
        assertNull(state.getErrorMessage());
    }

    @Test
    void keepsEverythingSet() {
        LoginState state = new LoginState();
        state.setEmail("demo@utoronto.ca");
        state.setPassword("CampusDemo1!");
        state.setErrorMessage("Please enter a password.");

        assertEquals("demo@utoronto.ca", state.getEmail());
        assertEquals("CampusDemo1!", state.getPassword());
        assertEquals("Please enter a password.", state.getErrorMessage());
    }
}
