package interface_adapter.login;

import org.junit.jupiter.api.Test;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInputData;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link LoginController}.
 */
final class LoginControllerTest {
    @Test
    void passesEmailAndPasswordToTheInteractor() {
        LoginInputData[] received = new LoginInputData[1];
        LoginInputBoundary interactor = inputData -> received[0] = inputData;

        new LoginController(interactor).execute("demo@utoronto.ca", "CampusDemo1!");

        assertEquals("demo@utoronto.ca", received[0].getEmail());
        assertEquals("CampusDemo1!", received[0].getPassword());
    }
}
