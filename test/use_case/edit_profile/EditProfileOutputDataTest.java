package use_case.edit_profile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link EditProfileOutputData}.
 *
 * @author Tony Lin
 */
final class EditProfileOutputDataTest {
    @Test
    void keepsEveryField() {
        EditProfileOutputData data = new EditProfileOutputData("tony", "Tony Lin", "pic.png", "Hi", "Mississauga");

        assertEquals("tony", data.getUsername());
        assertEquals("Tony Lin", data.getDisplayName());
        assertEquals("pic.png", data.getProfileImage());
        assertEquals("Hi", data.getBio());
        assertEquals("Mississauga", data.getCampus());
    }
}
