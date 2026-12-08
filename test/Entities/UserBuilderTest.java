package Entities;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class UserBuilderTest {
    @Test void buildsProfileAccountAndReviewAverage() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 12, 0);
        Review review = new Review("r", null, null, 1, 4, "Helpful", true, time);
        User user = new UserBuilder().firstName("Sam").lastName("Lee").username("sam")
                .email("sam@utoronto.ca").profileImage("photo.jpg").bio("Student").campus("UTM")
                .reviews(List.of(review)).accountCreatedDate(time).build();
        assertAll(() -> assertEquals("Sam", user.getFirstName()),
                () -> assertEquals("Lee", user.getLastName()),
                () -> assertEquals("sam", user.getUsername()),
                () -> assertEquals("sam@utoronto.ca", user.getEmail()),
                () -> assertEquals("photo.jpg", user.getProfileImage()),
                () -> assertEquals("Student", user.getBio()),
                () -> assertEquals("UTM", user.getCampus()),
                () -> assertEquals(4f, user.getUserRating()),
                () -> assertEquals(time, user.getAccountCreatedDate()));
    }

    @Test void copiesInputsAndKeepsBuiltUsersIndependent() {
        UserProfile profile = new UserProfile("Sam", "Lee", null, null, "UTM");
        Listing listing = new Listing();
        List<Listing> listings = new ArrayList<>(List.of(listing));
        UserBuilder builder = new UserBuilder().profile(profile).listings(listings);
        profile.setFirstName("Changed");
        listings.clear();
        User first = builder.build();
        first.setFirstName("First only");
        first.removeListing(listing);
        User second = builder.build();
        assertEquals("Sam", second.getFirstName());
        assertEquals(List.of(listing), second.getListings());
        User empty = builder.profile(null).listings(null).reviews(null).build();
        assertNotNull(empty.getProfile());
        assertTrue(empty.getListings().isEmpty());
        assertTrue(empty.getReviews().isEmpty());
        assertEquals(0f, empty.getUserRating());
    }
}
