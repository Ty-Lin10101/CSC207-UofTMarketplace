package use_case.edit_profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link EditProfileInputData}.
 *
 * @author Tony Lin
 */
final class EditProfileInputDataTest {
    @Test
    void keepsEveryField() {
        EditProfileInputData data = new EditProfileInputData("tony", "Tony Lin", "pic.png", "Hi", "Scarborough");

        assertEquals("tony", data.getUsername());
        assertEquals("Tony Lin", data.getDisplayName());
        assertEquals("pic.png", data.getProfileImage());
        assertEquals("Hi", data.getBio());
        assertEquals("Scarborough", data.getCampus());
    }
}
