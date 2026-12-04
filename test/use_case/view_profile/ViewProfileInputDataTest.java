package use_case.view_profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for {@link ViewProfileInputData}.
 *
 * @author Tony Lin
 */
final class ViewProfileInputDataTest {
    @Test
    void keepsTheUsername() {
        assertEquals("tony", new ViewProfileInputData("tony").getUsername());
    }

    @Test
    void allowsNoUsername() {
        assertNull(new ViewProfileInputData(null).getUsername());
    }
}
