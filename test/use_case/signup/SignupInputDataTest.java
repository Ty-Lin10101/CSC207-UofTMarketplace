package use_case.signup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link SignupInputData}.
 */
final class SignupInputDataTest {
    @Test
    void keepsEveryField() {
        SignupInputData data = new SignupInputData("Tony", "Lin", "tony", "tony@utoronto.ca", "Pass1!aa",
                "Pass1!ab", "St. George");

        assertEquals("Tony", data.getFirstName());
        assertEquals("Lin", data.getLastName());
        assertEquals("tony", data.getUsername());
        assertEquals("tony@utoronto.ca", data.getEmail());
        assertEquals("Pass1!aa", data.getPassword());
        assertEquals("Pass1!ab", data.getRepeatPassword());
        assertEquals("St. George", data.getCampus());
    }
}
