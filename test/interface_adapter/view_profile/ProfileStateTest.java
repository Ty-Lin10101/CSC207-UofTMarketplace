package interface_adapter.view_profile;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ProfileState}.
 *
 * @author Tony Lin
 */
final class ProfileStateTest {
    @Test
    void startsEmpty() {
        ProfileState state = new ProfileState();
        assertEquals("", state.getUsername());
        assertEquals("", state.getDisplayName());
        assertEquals("", state.getMessage());
        assertTrue(state.getListings().isEmpty());
        assertFalse(state.isOwnProfile());
        assertFalse(state.isEditing());
    }

    @Test
    void keepsEverythingSet() {
        ProfileState state = new ProfileState();
        state.setUsername("tony");
        state.setDisplayName("Tony Lin");
        state.setProfileImage("pic.png");
        state.setBio("Hi");
        state.setCampus("St. George");
        state.setRating("Rating: 5.0 / 5");
        state.setOwnProfile(true);
        state.setEditing(true);
        state.setMessage("Profile saved.");

        assertEquals("tony", state.getUsername());
        assertEquals("Tony Lin", state.getDisplayName());
        assertEquals("pic.png", state.getProfileImage());
        assertEquals("Hi", state.getBio());
        assertEquals("St. George", state.getCampus());
        assertEquals("Rating: 5.0 / 5", state.getRating());
        assertTrue(state.isOwnProfile());
        assertTrue(state.isEditing());
        assertEquals("Profile saved.", state.getMessage());
    }

    @Test
    void listingsAreCopiedAndReadOnly() {
        List<ProfileState.ListingRow> listings = new ArrayList<>(List.of(new ProfileState.ListingRow(7, "Lamp", "$12.50")));
        ProfileState state = new ProfileState();
        state.setListings(listings);

        listings.clear();
        assertEquals(1, state.getListings().size());
        assertThrows(UnsupportedOperationException.class, () -> state.getListings().clear());
    }

    @Test
    void listingRowKeepsIdTitleAndPrice() {
        ProfileState.ListingRow row = new ProfileState.ListingRow(7, "Lamp", "$12.50");
        assertEquals(7, row.getId());
        assertEquals("Lamp", row.getTitle());
        assertEquals("$12.50", row.getPrice());
    }
}
