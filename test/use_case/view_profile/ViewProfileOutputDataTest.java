package use_case.view_profile;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ViewProfileOutputData} and its listing summaries.
 *
 * @author Tony Lin
 */
final class ViewProfileOutputDataTest {
    @Test
    void keepsEveryField() {
        ViewProfileOutputData data = new ViewProfileOutputData("tony", "Tony Lin", "pic.png", "Hi", "St. George",
                4.5, true, List.of(new ViewProfileOutputData.ListingSummary(7, "Lamp", 12.5)));

        assertEquals("tony", data.getUsername());
        assertEquals("Tony Lin", data.getDisplayName());
        assertEquals("pic.png", data.getProfileImage());
        assertEquals("Hi", data.getBio());
        assertEquals("St. George", data.getCampus());
        assertEquals(4.5, data.getRating(), 0.001);
        assertTrue(data.isOwnProfile());
        ViewProfileOutputData.ListingSummary listing = data.getActiveListings().get(0);
        assertEquals(7, listing.getId());
        assertEquals("Lamp", listing.getTitle());
        assertEquals(12.5, listing.getPrice(), 0.001);
    }

    @Test
    void listingsAreACopyThatCannotBeChanged() {
        List<ViewProfileOutputData.ListingSummary> listings = new ArrayList<>();
        listings.add(new ViewProfileOutputData.ListingSummary(1, "Book", 20));
        ViewProfileOutputData data = new ViewProfileOutputData("a", "A", "", "", "", 0, false, listings);

        listings.clear();
        assertEquals(1, data.getActiveListings().size());
        assertThrows(UnsupportedOperationException.class, () -> data.getActiveListings().clear());
    }
}
