package Entities;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserProfileTest {
    @Test void copyPreservesAllFieldsAndCanBeEditedIndependently() {
        UserProfile original = new UserProfile("Sam", "Lee", "photo.jpg", "Student", "UTM");
        UserProfile copy = new UserProfile(original);
        original.setFirstName("Alex");
        original.setLastName("Smith");
        original.setProfileImage("new.jpg");
        original.setBio("Changed");
        original.setCampus("UTSG");
        assertAll(() -> assertEquals("Sam", copy.getFirstName()),
                () -> assertEquals("Lee", copy.getLastName()),
                () -> assertEquals("photo.jpg", copy.getProfileImage()),
                () -> assertEquals("Student", copy.getBio()),
                () -> assertEquals("UTM", copy.getCampus()));
    }
}
