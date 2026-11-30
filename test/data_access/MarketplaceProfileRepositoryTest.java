package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Listing;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;
import profile.entity.ProfileDetails;
import profile.entity.PublicProfile;

class MarketplaceProfileRepositoryTest {
    private InMemoryMarketplaceDataAccessObject store;
    private MarketplaceProfileRepository profiles;
    private User user;

    @BeforeEach
    void setUp() throws IOException {
        store = new InMemoryMarketplaceDataAccessObject();
        user = new UserBuilder().firstName("Tony").lastName("Lin").username("tony").bio("Hi")
                .campus("Scarborough").build();
        store.save(user);
        store.saveListing(new ListingBuilder().name("Lamp").price(10).seller(user).build());
        store.saveListing(new ListingBuilder().name("Old desk").price(5).seller(user)
                .status(Listing.Status.Sold).build());
        profiles = new MarketplaceProfileRepository(store);
    }

    @Test
    void profileShowsAccountDetailsAndListings() {
        final PublicProfile profile = profiles.findById("tony").orElseThrow();
        assertEquals("Tony Lin", profile.details.displayName);
        assertEquals("Scarborough", profile.details.campus);
        assertEquals("Hi", profile.details.bio);
        assertEquals(2, profile.listings.size());
        assertTrue(profile.listings.get(0).active);
        assertFalse(profile.listings.get(1).active);
        assertFalse(profiles.findById("nobody").isPresent());
    }

    @Test
    void currentUserComesFromTheSession() {
        assertNull(profiles.userId());
        store.setCurrentUsername("tony");
        assertEquals("tony", profiles.userId());
    }

    @Test
    void editingUpdatesTheAccount() {
        profiles.updateDetails("tony", new ProfileDetails("Tony Q Lin", "me.png", "New bio", "Mississauga"));
        assertEquals("Tony", user.getFirstName());
        assertEquals("Q Lin", user.getLastName());
        assertEquals("me.png", user.getProfileImage());
        assertEquals("Mississauga", user.getCampus());
        profiles.updateDetails("tony", new ProfileDetails("Tony", "", "", "Mississauga"));
        assertEquals("", user.getLastName());
        assertFalse(profiles.updateDetails("ghost", new ProfileDetails("G", "", "", "St. George")).isPresent());
    }

    @Test
    void missingNameAndUnknownCampusFallBackToValidValues() {
        store.save(new UserBuilder().username("blank").campus("Moon").build());
        final PublicProfile profile = profiles.findById("blank").orElseThrow();
        assertEquals("blank", profile.details.displayName);
        assertEquals("St. George", profile.details.campus);
    }
}
