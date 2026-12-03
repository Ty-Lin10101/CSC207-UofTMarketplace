package use_case.logout;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link LogoutOutputData}.
 */
final class LogoutOutputDataTest {
    @Test
    void keepsTheUsername() {
        assertEquals("demo", new LogoutOutputData("demo").getUsername());
    }
}
