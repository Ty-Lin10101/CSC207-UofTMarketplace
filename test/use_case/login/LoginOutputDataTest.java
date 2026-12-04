package use_case.login;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link LoginOutputData}.
 */
final class LoginOutputDataTest {
    @Test
    void keepsUsernameAndEmail() {
        LoginOutputData data = new LoginOutputData("demo", "demo@utoronto.ca");
        assertEquals("demo", data.getUsername());
        assertEquals("demo@utoronto.ca", data.getEmail());
    }
}
