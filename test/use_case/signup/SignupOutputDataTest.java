package use_case.signup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link SignupOutputData}.
 */
final class SignupOutputDataTest {
    @Test
    void keepsUsernameAndEmail() {
        SignupOutputData data = new SignupOutputData("tony", "tony@utoronto.ca");
        assertEquals("tony", data.getUsername());
        assertEquals("tony@utoronto.ca", data.getEmail());
    }
}
