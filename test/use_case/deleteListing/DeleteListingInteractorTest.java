package use_case.deleteListing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryMarketplaceDataAccessObject;
import data_access.deleteListing.InMemoryDeleteListingDataAccessObject;
import Entities.Listing;
import Entities.User;
import interface_adapter.deleteListing.DeleteListingController;
import interface_adapter.deleteListing.DeleteListingPresenter;
import interface_adapter.deleteListing.DeleteListingViewModel;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;

class DeleteListingInteractorTest {
    @Test
    void ownerDeletionRemovesListingFromSearchStore() throws IOException {
        User seller = user("seller");
        InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject(seller);
        Listing listing = listing(seller);
        store.saveListing(listing);

        DeleteListingViewModel model = new DeleteListingViewModel();
        DeleteListingController controller = new DeleteListingController(new DeleteListingInteractor(
                new InMemoryDeleteListingDataAccessObject(store), store,
                new DeleteListingPresenter(model)));
        controller.execute(listing.getId());

        assertTrue(model.isDeleted());
        assertEquals(listing.getId(), model.getDeletedListingId());
        assertTrue(store.findListingsByKeyword("desk").isEmpty());
        assertNull(store.getListingByID(listing.getId()));
    }

    @Test
    void anotherAccountCannotDeleteListing() throws IOException {
        User seller = user("seller");
        User buyer = user("buyer");
        InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject(seller);
        store.save(buyer);
        Listing listing = listing(seller);
        store.saveListing(listing);
        store.setCurrentUsername("buyer");

        DeleteListingViewModel model = new DeleteListingViewModel();
        DeleteListingInteractor interactor = new DeleteListingInteractor(
                new InMemoryDeleteListingDataAccessObject(store), store,
                new DeleteListingPresenter(model));
        interactor.execute(new DeleteListingInputData(listing.getId()));

        assertFalse(model.isDeleted());
        assertEquals("This listing is unavailable or you do not own it.", model.getErrorMessage());
        assertEquals(listing, store.getListingByID(listing.getId()));
    }

    @Test
    void signedOutUserCannotDeleteListing() throws IOException {
        User seller = user("seller");
        InMemoryMarketplaceDataAccessObject store = new InMemoryMarketplaceDataAccessObject(seller);
        Listing listing = listing(seller);
        store.saveListing(listing);
        store.setCurrentUsername(null);

        DeleteListingViewModel model = new DeleteListingViewModel();
        DeleteListingInteractor interactor = new DeleteListingInteractor(
                new InMemoryDeleteListingDataAccessObject(store), store,
                new DeleteListingPresenter(model));
        interactor.execute(new DeleteListingInputData(listing.getId()));

        assertFalse(model.isDeleted());
        assertEquals("Sign in to delete your listing.", model.getErrorMessage());
        assertEquals(listing, store.getListingByID(listing.getId()));
    }

    private static User user(String username) {
        return new User(username, "Test", username, username + "@utoronto.ca", "Password123!",
                "", "", "St. George");
    }

    private static Listing listing(User seller) {
        Listing listing = new Listing();
        listing.setName("Oak desk");
        listing.setDescription("A desk");
        listing.setPrice(20);
        listing.setCategories(List.of("Furniture"));
        listing.setSeller(seller);
        return listing;
    }
}
