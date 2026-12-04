package interface_adapter.signup;

import org.junit.jupiter.api.Test;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInputData;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link SignupController}.
 */
final class SignupControllerTest {
    @Test
    void packsTheFormIntoInputData() {
        SignupInputData[] received = new SignupInputData[1];
        SignupInputBoundary interactor = inputData -> received[0] = inputData;

        new SignupController(interactor).execute("Tony", "Lin", "tony", "tony@utoronto.ca", "Pass1!aa",
                "Pass1!aa", "Scarborough");

        assertEquals("Tony", received[0].getFirstName());
        assertEquals("Lin", received[0].getLastName());
        assertEquals("tony", received[0].getUsername());
        assertEquals("tony@utoronto.ca", received[0].getEmail());
        assertEquals("Pass1!aa", received[0].getPassword());
        assertEquals("Pass1!aa", received[0].getRepeatPassword());
        assertEquals("Scarborough", received[0].getCampus());
    }
}
