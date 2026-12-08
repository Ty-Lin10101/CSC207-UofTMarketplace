package Entities;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {
    private static Review review(float stars) {
        return new Review("review-" + stars, null, null, 1, stars, "", true, LocalDateTime.now());
    }

    @Test void reviewsUpdateAverageAndIgnoreNullOrRepeatedReview() {
        User user = new User();
        assertEquals(0f, user.getUserRating());
        Review first = review(5);
        user.addReview(first);
        user.addReview(first);
        user.addReview(null);
        user.addReview(review(2));
        assertEquals(2, user.getReviews().size());
        assertEquals(3.5f, user.getUserRating());
    }

    @Test void replacingReviewsFiltersNullsCopiesInputAndResetsRating() {
        User user = new User();
        List<Review> source = new ArrayList<>(Arrays.asList(review(4), null, review(2)));
        user.setReviews(source);
        source.clear();
        assertEquals(3f, user.getUserRating());
        List<Review> snapshot = user.getReviews();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.clear());
        user.setReviews(null);
        assertEquals(0f, user.getUserRating());
        assertTrue(user.getReviews().isEmpty());
        assertEquals(2, snapshot.size());
    }

    @Test void listingsIgnoreNullAndDuplicatesAndCanBeRemoved() {
        User user = new User();
        Listing listing = new Listing();
        List<Listing> source = new ArrayList<>(List.of(listing));
        user.setListings(source);
        source.clear();
        user.addListing(listing);
        user.addListing(null);
        assertEquals(List.of(listing), user.getListings());
        user.removeListing(null);
        user.removeListing(listing);
        assertTrue(user.getListings().isEmpty());
        user.setListings(null);
        assertTrue(user.getListings().isEmpty());
    }

    @Test void assigningProfileCopiesItAndNullResetsIt() {
        UserProfile profile = new UserProfile("Sam", "Lee", "photo.jpg", "Bio", "UTM");
        User user = new User();
        user.setProfile(profile);
        profile.setFirstName("Changed");
        assertEquals("Sam", user.getFirstName());
        user.setLastName("Smith");
        assertEquals("Lee", profile.getLastName());
        user.setProfile(null);
        assertNotNull(user.getProfile());
        assertNull(user.getFirstName());
    }

    @Test void passwordsAreSaltedMatchOnlyCorrectCandidateAndCanBeCleared() {
        User first = new User();
        User second = new User();
        first.setPassword("Secret123!");
        second.setPassword("Secret123!");
        assertNotEquals("Secret123!", first.getPassword());
        assertNotEquals(first.getPassword(), second.getPassword());
        assertTrue(first.matchesPassword("Secret123!"));
        assertFalse(first.matchesPassword("wrong"));
        assertFalse(first.matchesPassword(null));
        first.setPassword(null);
        assertNull(first.getPassword());
        assertFalse(first.matchesPassword("Secret123!"));
    }
}
