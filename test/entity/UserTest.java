package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

class UserTest {
    private static Listing listingWithId(int id) {
        final Listing listing = new Listing();
        listing.setId(id);
        return listing;
    }

    @Test
    void passwordIsStoredHashedAndCanBeChecked() {
        final User user = new UserBuilder().username("tyler").password("Secret1!").build();
        assertFalse("Secret1!".equals(user.getPasswordHash()));
        assertTrue(user.checkPassword("Secret1!"));
        assertFalse(user.checkPassword("wrong"));
    }

    @Test
    void userWithoutPasswordCannotLogIn() {
        final User user = new UserBuilder().username("tyler").build();
        assertNull(user.getPasswordHash());
        assertFalse(user.checkPassword(""));
    }

    @Test
    void sameListingLoadedTwiceIsBookmarkedOnce() {
        final User user = new User();
        user.addBookmark(listingWithId(7));
        user.addBookmark(listingWithId(7));
        assertEquals(1, user.getBookmarks().size());
        assertTrue(user.hasBookmark(listingWithId(7)));
        assertTrue(user.removeBookmark(listingWithId(7)));
        assertTrue(user.getBookmarks().isEmpty());
    }

    @Test
    void unsavedListingsAreComparedByIdentity() {
        final User user = new User();
        final Listing first = new Listing();
        user.addBookmark(first);
        user.addBookmark(new Listing());
        assertEquals(2, user.getBookmarks().size());
        assertTrue(user.removeBookmark(first));
        assertEquals(1, user.getBookmarks().size());
    }

    @Test
    void listsReturnedToCallersCannotChangeTheUser() {
        final User user = new User();
        assertThrows(UnsupportedOperationException.class, () -> user.getBookmarks().add(new Listing()));
        assertThrows(UnsupportedOperationException.class, () -> user.getListings().add(new Listing()));
    }

    @Test
    void ratingIsTheAverageOfReviews() {
        final User seller = new User();
        assertEquals(0f, seller.getUserRating(), 0.001f);
        seller.addReview(new Review("1", new User(), seller, 1, 5f, "", true, LocalDateTime.now()));
        seller.addReview(new Review("2", new User(), seller, 1, 4f, "", true, LocalDateTime.now()));
        assertEquals(4.5f, seller.getUserRating(), 0.001f);
        seller.setReviews(List.of());
        assertEquals(0f, seller.getUserRating(), 0.001f);
    }

    @Test
    void reviewRatingMustBeOneToFiveStars() {
        assertThrows(IllegalArgumentException.class,
                () -> new Review("1", null, null, 1, 0f, "", true, LocalDateTime.now()));
        assertThrows(IllegalArgumentException.class,
                () -> new Review("1", null, null, 1, 5.5f, "", true, LocalDateTime.now()));
    }
}
