package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Listing;
import entity.ListingBuilder;
import entity.User;
import entity.UserBuilder;

class InMemoryMarketplaceDataAccessObjectTest {
    private InMemoryMarketplaceDataAccessObject store;
    private User seller;

    @BeforeEach
    void setUp() {
        store = new InMemoryMarketplaceDataAccessObject();
        seller = new UserBuilder().username("Tony").email("Tony@Mail.UToronto.ca").build();
        store.save(seller);
    }

    @Test
    void usersAreFoundIgnoringCase() {
        assertTrue(store.existsByUsername("TONY"));
        assertTrue(store.existsByEmail("tony@mail.utoronto.ca"));
        assertSame(seller, store.getByEmail(" TONY@mail.utoronto.ca "));
        assertSame(seller, store.getUser("tony"));
        assertFalse(store.existsByUsername(null));
        assertNull(store.getByEmail(null));
        assertNull(store.getUser(null));
    }

    @Test
    void sessionTracksTheCurrentUser() {
        assertFalse(store.getCurrentUser().isPresent());
        store.setCurrentUsername("TONY");
        assertEquals("tony", store.getCurrentUsername());
        assertSame(seller, store.getCurrentUser().orElseThrow());
        store.setCurrentUsername(null);
        assertNull(store.getCurrentUsername());
    }

    @Test
    void savingAListingAssignsIdsAndLinksTheSeller() throws IOException {
        final Listing first = new ListingBuilder().name("Lamp").seller(seller).build();
        final Listing second = new ListingBuilder().name("Desk").seller(seller).build();
        store.saveListing(first);
        store.saveListing(second);
        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertSame(second, store.getListingById(2));
        assertEquals(List.of(first, second), seller.getListings());
    }

    @Test
    void listingsFromUnknownSellersOrWithIdsAreRefused() throws IOException {
        final User stranger = new UserBuilder().username("stranger").build();
        assertThrows(IOException.class,
                () -> store.saveListing(new ListingBuilder().name("Lamp").seller(stranger).build()));
        assertThrows(IOException.class, () -> store.saveListing(new ListingBuilder().name("Lamp").build()));
        final Listing saved = new ListingBuilder().name("Lamp").seller(seller).build();
        store.saveListing(saved);
        assertThrows(IOException.class, () -> store.saveListing(saved));
    }

    @Test
    void keywordSearchLooksAtTitleDescriptionAndCategory() throws IOException {
        store.saveListing(new ListingBuilder().name("Lamp").description("Bright LED").categories(List.of("Home"))
                .seller(seller).build());
        assertEquals(1, store.findListingsByKeyword("led").size());
        assertEquals(1, store.findListingsByKeyword("HOME").size());
        assertEquals(1, store.findListingsByKeyword("").size());
        assertEquals(1, store.findListingsByKeyword(null).size());
        assertTrue(store.findListingsByKeyword("sofa").isEmpty());
    }
}
