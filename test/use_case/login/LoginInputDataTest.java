package use_case.login;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link LoginInputData}.
 */
final class LoginInputDataTest {
    @Test
    void keepsEmailAndPassword() {
        LoginInputData data = new LoginInputData("demo@utoronto.ca", "CampusDemo1!");
        assertEquals("demo@utoronto.ca", data.getEmail());
        assertEquals("CampusDemo1!", data.getPassword());
    }
}
