package interface_adapter.signup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link SignupState}.
 */
final class SignupStateTest {
    @Test
    void startsEmptyWithNoError() {
        SignupState state = new SignupState();
        assertEquals("", state.getFirstName());
        assertEquals("", state.getEmail());
        assertEquals("", state.getPassword());
        assertNull(state.getErrorMessage());
    }

    @Test
    void keepsEverythingSet() {
        SignupState state = new SignupState();
        state.setFirstName("Tony");
        state.setLastName("Lin");
        state.setUsername("tony");
        state.setEmail("tony@utoronto.ca");
        state.setPassword("Pass1!aa");
        state.setRepeatPassword("Pass1!ab");
        state.setCampus("St. George");
        state.setErrorMessage("Passwords do not match.");

        assertEquals("Tony", state.getFirstName());
        assertEquals("Lin", state.getLastName());
        assertEquals("tony", state.getUsername());
        assertEquals("tony@utoronto.ca", state.getEmail());
        assertEquals("Pass1!aa", state.getPassword());
        assertEquals("Pass1!ab", state.getRepeatPassword());
        assertEquals("St. George", state.getCampus());
        assertEquals("Passwords do not match.", state.getErrorMessage());
    }
}
