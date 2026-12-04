package use_case.logout;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link LogoutInputData}.
 */
final class LogoutInputDataTest {
    @Test
    void keepsTheUsername() {
        assertEquals("demo", new LogoutInputData("demo").getUsername());
        assertNull(new LogoutInputData(null).getUsername());
    }
}
